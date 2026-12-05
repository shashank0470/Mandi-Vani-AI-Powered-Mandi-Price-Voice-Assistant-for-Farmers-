package com.example.mandi.controller;

import com.example.mandi.service.AiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * AI-powered crop advisory endpoint.
 *
 * POST /api/advisory
 * Body: { "crop": "onion", "town": "Pune", "current_modal": 3400, "trend": "up", "language": "en" }
 * Returns: { "advice": "..." }
 */
@RestController
@RequestMapping("/api")
public class AdvisoryController {

    private final AiService aiService;

    @Autowired
    public AdvisoryController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/advisory")
    public ResponseEntity<Map<String, Object>> advisory(@RequestBody AdvisoryRequest request) {
        String advice = aiService.getAdvisory(
                request.crop(),
                request.town(),
                request.currentModal(),
                request.trend(),
                request.language()
        );
        return ResponseEntity.ok(Map.of("advice", advice, "ai_enabled", aiService.isEnabled()));
    }

    @GetMapping("/ai/status")
    public ResponseEntity<Map<String, Object>> aiStatus() {
        return ResponseEntity.ok(Map.of(
                "ai_enabled", aiService.isEnabled(),
                "provider", "llm"
        ));
    }

    public record AdvisoryRequest(
            String crop,
            String town,
            String currentModal,
            String trend,
            String language
    ) {
    }
}
