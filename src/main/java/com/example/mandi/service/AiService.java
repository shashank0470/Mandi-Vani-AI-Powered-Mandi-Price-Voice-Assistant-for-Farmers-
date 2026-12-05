package com.example.mandi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI service for Mandi Vani.
 *
 * Provides two capabilities:
 *  1. Intent extraction — convert free-text farmer queries into structured
 *     {crops, town, max_km, intent} so the matcher can be augmented or replaced.
 *  2. Crop advisory — answer "should I sell now or wait?" and "what should I plant?"
 *     using an LLM with current price context.
 *
 * Supports OpenAI-compatible APIs and Google Gemini.
 *
 * If no AI provider is configured, all methods return safe fallbacks so the app
 * works fully without AI.
 */
@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${mandi.ai.provider:none}")
    private String provider;

    @Value("${mandi.ai.api-key:}")
    private String apiKey;

    @Value("${mandi.ai.model:gemini-pro}")
    private String model;

    @Value("${mandi.ai.base-url:https://generativelanguage.googleapis.com/v1beta}")
    private String baseUrl;

    public AiService(WebClient webClient, ObjectMapper objectMapper) {
        this.webClient = webClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Whether AI is enabled and configured.
     */
    public boolean isEnabled() {
        return !"none".equalsIgnoreCase(provider) && apiKey != null && !apiKey.isBlank();
    }

    /**
     * Extract structured intent from a farmer's free-text query.
     * Returns a map with keys: crops (List<String>), town (String),
     * max_km (Integer), intent (String: price_lookup|price_trend|advisory|unknown),
     * confidence (Double).
     *
     * Falls back to empty map if AI is disabled or the call fails.
     */
    public Map<String, Object> extractIntent(String text) {
        if (!isEnabled() || text == null || text.isBlank()) {
            return Map.of();
        }

        String prompt = """
            You are an assistant for Indian farmers. Extract structured intent from the query.
            Query: "%s"
            Languages may be English, Hindi, Marathi, or code-mixed (Hinglish/Minglish).
            
            Return ONLY valid JSON with these keys:
            - "crops": array of crop names mentioned (e.g., ["onion", "tomato", "potato"])
            - "town": town or city name mentioned (e.g., "Pune"), or null
            - "max_km": max distance in km if mentioned, else null
            - "intent": one of ["price_lookup", "price_trend", "advisory", "unknown"]
            - "confidence": 0.0 to 1.0
            
            Examples:
            "pyaaz ka bhav Pune mein kya hai" -> {"crops":["onion"],"town":"Pune","max_km":null,"intent":"price_lookup","confidence":0.95}
            "potato tomato cabbage aur onion ke bhav kya hain Nagpur mein" -> {"crops":["potato","tomato","cabbage","onion"],"town":"Nagpur","max_km":null,"intent":"price_lookup","confidence":0.9}
            "should I sell onion today or wait" -> {"crops":["onion"],"town":null,"max_km":null,"intent":"price_trend","confidence":0.85}
            "what crop should I plant next season" -> {"crops":[],"town":null,"max_km":null,"intent":"advisory","confidence":0.8}
            """.formatted(escape(text));

        try {
            String response = callChat(prompt);
            if (response == null || response.isBlank()) {
                return Map.of();
            }
            // Strip markdown code fences if present
            response = response.trim();
            if (response.startsWith("```")) {
                response = response.replaceFirst("^```json\\s*", "").replaceFirst("```$", "").trim();
            }
            JsonNode node = objectMapper.readTree(response);
            Map<String, Object> result = new HashMap<>();
            result.put("crops", asStringList(node.get("crops")));
            result.put("town", asText(node.get("town")));
            result.put("max_km", asInteger(node.get("max_km")));
            result.put("intent", asText(node.get("intent")));
            result.put("confidence", asDouble(node.get("confidence")));
            return result;
        } catch (Exception e) {
            log.warn("AI intent extraction failed: {}", e.getMessage());
            return Map.of();
        }
    }

    /**
     * Get crop advisory from LLM given current price context.
     * Returns plain-language advice in the farmer's language.
     */
    public String getAdvisory(String crop, String town, String currentModal,
                              String trend, String language) {
        if (!isEnabled()) {
            return fallbackAdvisory(crop, trend, language);
        }

        String langLabel = switch (language == null ? "en" : language.toLowerCase()) {
            case "hi" -> "Hindi";
            case "mr" -> "Marathi";
            default -> "English";
        };

        String prompt = """
            You are a wise agricultural advisor for Indian farmers. Speak in %s.
            
            Farmer context:
            - Crop: %s
            - Town/market: %s
            - Current modal price: Rs %s per quintal
            - Price trend: %s (up/down/stable/no_history)
            
            Give practical, honest advice in 2-3 short sentences:
            1. Should they sell today or wait?
            2. What should they watch for next?
            3. One simple tip (transport, variety, mandi choice).
            
            Do NOT promise guaranteed profits. Use simple words. Do NOT use markdown.
            """.formatted(langLabel, crop, town, currentModal, trend);

        try {
            return callChat(prompt);
        } catch (Exception e) {
            log.warn("AI advisory failed: {}", e.getMessage());
            return fallbackAdvisory(crop, trend, language);
        }
    }

    /* ------------------------------------------------------------------------
       Private helpers
       ----------------------------------------------------------------------- */

    private String callChat(String prompt) {
        if ("gemini".equalsIgnoreCase(provider)) {
            return callGemini(prompt);
        } else {
            return callOpenAI(prompt);
        }
    }

    /**
     * Call OpenAI-compatible chat completions API.
     */
    private String callOpenAI(String prompt) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "You are a helpful assistant for Indian farmers."));
        messages.add(Map.of("role", "user", "content", prompt));
        body.put("messages", messages);
        body.put("temperature", 0.3);
        body.put("max_tokens", 400);

        try {
            String json = webClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (json == null) {
                return null;
            }
            JsonNode node = objectMapper.readTree(json);
            JsonNode choices = node.get("choices");
            if (choices != null && choices.isArray() && choices.size() > 0) {
                return choices.get(0).get("message").get("content").asText();
            }
            return null;
        } catch (Exception e) {
            log.warn("OpenAI LLM call failed: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Call Google Gemini generateContent API.
     * Endpoint: POST {baseUrl}/models/{model}:generateContent?key={apiKey}
     * Request:  {"contents": [{"parts": [{"text": "..."}]}]}
     * Response: {"candidates": [{"content": {"parts": [{"text": "..."}]}]}}
     */
    private String callGemini(String prompt) {
        String uri = String.format("%s/models/%s:generateContent?key=%s",
                baseUrl.replaceAll("/+$", ""), model, apiKey);

        Map<String, Object> part = new HashMap<>();
        part.put("text", prompt);
        List<Map<String, Object>> partsList = new ArrayList<>();
        partsList.add(part);
        Map<String, Object> contentObj = new HashMap<>();
        contentObj.put("parts", partsList);
        List<Map<String, Object>> contentsList = new ArrayList<>();
        contentsList.add(contentObj);
        Map<String, Object> body = new HashMap<>();
        body.put("contents", contentsList);

        try {
            String json = webClient.post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (json == null) {
                return null;
            }
            JsonNode node = objectMapper.readTree(json);
            JsonNode candidates = node.get("candidates");
            if (candidates != null && candidates.isArray() && candidates.size() > 0) {
                JsonNode content = candidates.get(0).get("content");
                if (content != null) {
                    JsonNode parts = content.get("parts");
                    if (parts != null && parts.isArray() && parts.size() > 0) {
                        return parts.get(0).get("text").asText();
                    }
                }
            }
            return null;
        } catch (Exception e) {
            log.warn("Gemini LLM call failed: {}", e.getMessage());
            return null;
        }
    }

    private String fallbackAdvisory(String crop, String trend, String language) {
        if ("hi".equalsIgnoreCase(language)) {
            if ("up".equalsIgnoreCase(trend)) {
                return "भाव बढ़ रहे हैं। एक हफ्ते रुकें और फिर बेचें।";
            } else if ("down".equalsIgnoreCase(trend)) {
                return "भाव गिर रहे हैं। जल्दी बेचना बेहतर है।";
            } else {
                return "भाव स्थिर हैं। अपनी सुविधा के अनुसार बेचें।";
            }
        } else if ("mr".equalsIgnoreCase(language)) {
            if ("up".equalsIgnoreCase(trend)) {
                return "भाव वाढत आहेत. एक आठवडा थांबा, त्यानंतर विका.";
            } else if ("down".equalsIgnoreCase(trend)) {
                return "भाव घेत आहेत. लवकर विकणे चांगले.";
            } else {
                return "भाव स्थिर आहेत. आपल्या सोयीनुसार विका.";
            }
        } else {
            if ("up".equalsIgnoreCase(trend)) {
                return "Prices are rising. Consider waiting a few days before selling.";
            } else if ("down".equalsIgnoreCase(trend)) {
                return "Prices are falling. It may be better to sell soon.";
            } else {
                return "Prices are stable. Sell when it is convenient for you.";
            }
        }
    }

    private List<String> asStringList(JsonNode node) {
        if (node == null || !node.isArray()) {
            return List.of();
        }
        List<String> list = new ArrayList<>();
        for (JsonNode n : node) {
            list.add(asText(n));
        }
        return list;
    }

    private String asText(JsonNode node) {
        return node == null || node.isNull() ? null : node.asText();
    }

    private Integer asInteger(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return node.asInt();
    }

    private Double asDouble(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return node.asDouble();
    }

    private String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
