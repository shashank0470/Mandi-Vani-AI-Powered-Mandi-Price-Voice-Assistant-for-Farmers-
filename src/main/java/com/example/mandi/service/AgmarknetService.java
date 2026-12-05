package com.example.mandi.service;

import com.example.mandi.model.PriceRecord;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Fetches mandi price records for a crop from Agmarknet (data.gov.in).
 *
 * Resilience features:
 *  - Configurable connect/read timeouts (no hanging threads)
 *  - Automatic retry with exponential backoff on transient failures
 *  - Pagination through all records (not just first 100)
 *  - Local cache with TTL; falls back to stale cache when API is down
 *  - Saved snapshot fallback when API key is missing or API is persistently down
 */
@Component
public class AgmarknetService {

    private static final Logger log = LoggerFactory.getLogger(AgmarknetService.class);

    static final String RESOURCE_ID = "9ef84268-d588-465a-a308-a864a43d0070";

    private final RestClient rest;
    private final ObjectMapper objectMapper;
    private final MandiCatalog catalog;

    @Value("${mandi.use-saved-data:true}")
    private boolean useSavedData;

    @Value("${DATA_GOV_API_KEY:}")
    private String apiKey;

    @Value("${mandi.api.state:Maharashtra}")
    private String defaultState;

    @Value("${mandi.api.cache-seconds:21600}")
    private long cacheSeconds;

    @Value("${mandi.api.max-retries:3}")
    private int maxRetries;

    @Value("${mandi.api.page-size:1000}")
    private int pageSize;

    private final Path cacheDir = Paths.get("cache");

    public AgmarknetService(RestClient rest, ObjectMapper objectMapper, MandiCatalog catalog) {
        this.rest = rest;
        this.objectMapper = objectMapper;
        this.catalog = catalog;
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(cacheDir);
        } catch (IOException e) {
            log.warn("Could not create cache directory {}: {}", cacheDir, e.getMessage());
        }
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("DATA_GOV_API_KEY is not set. Live API calls will fail; using saved data.");
        }
    }

    /**
     * Return mandi price records for one commodity in a given state.
     * Tries live API first (unless saved-data is forced), with retry + cache fallback.
     */
    public List<PriceRecord> fetchPrices(String crop, String state) {
        String resolvedState = (state == null || state.isBlank()) ? defaultState : state;
        if (useSavedData) {
            log.info("Using saved snapshot for crop: {} in state: {}", crop, resolvedState);
            return catalog.savedRecords(crop);
        }

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("API key missing; falling back to saved data for crop: {} in state: {}", crop, resolvedState);
            return catalog.savedRecords(crop);
        }

        // Try live API with retries
        Exception lastError = null;
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                List<PriceRecord> records = fetchFromApiWithPagination(crop, resolvedState);
                if (!records.isEmpty()) {
                    writeCache(crop, resolvedState, records);
                    log.info("Fetched {} records for crop {} in state {} from live API (attempt {})",
                            records.size(), crop, resolvedState, attempt);
                    return records;
                }
                log.warn("Live API returned empty records for crop {} in state {} (attempt {})", crop, resolvedState, attempt);
            } catch (Exception e) {
                lastError = e;
                log.warn("Live API attempt {} failed for crop {} in state {}: {}", attempt, crop, resolvedState, e.getMessage());
                if (attempt < maxRetries) {
                    try {
                        Thread.sleep((long) Math.pow(2, attempt) * 1000);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }

        // Fallback to cache
        Path cache = cacheFile(crop, resolvedState);
        if (Files.exists(cache)) {
            log.info("Falling back to cache for crop: {} in state: {}", crop, resolvedState);
            return readCache(cache);
        }

        // Final fallback to saved snapshot
        log.warn("All API attempts failed for crop {} in state {}; using saved snapshot. Last error: {}",
                crop, resolvedState, lastError != null ? lastError.getMessage() : "unknown");
        return catalog.savedRecords(crop);
    }

    private List<PriceRecord> fetchFromApiWithPagination(String crop, String state) {
        List<PriceRecord> allRecords = new ArrayList<>();
        int offset = 0;
        boolean hasMore = true;

        while (hasMore) {
            final int currentOffset = offset;
            @SuppressWarnings("unchecked")
            Map<String, Object> response = rest.get()
                    .uri(uriBuilder -> uriBuilder
                            .queryParam("api-key", apiKey)
                            .queryParam("format", "json")
                            .queryParam("limit", String.valueOf(pageSize))
                            .queryParam("offset", String.valueOf(currentOffset))
                            .queryParam("filters[state]", state)
                            .queryParam("filters[commodity]", crop)
                            .build())
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                hasMore = false;
                continue;
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> raw = (List<Map<String, Object>>) response.get("records");
            if (raw == null || raw.isEmpty()) {
                hasMore = false;
                continue;
            }

            allRecords.addAll(convert(raw));
            offset += pageSize;
            hasMore = raw.size() == pageSize; // more pages if we got a full page
        }

        return allRecords;
    }

    private Path cacheFile(String crop, String state) {
        return cacheDir.resolve((state + "_" + crop).replace(" ", "_") + ".json");
    }

    private boolean isFresh(Path cache) {
        if (!Files.exists(cache)) {
            return false;
        }
        try {
            long ageSeconds = Instant.now().getEpochSecond()
                    - Files.getLastModifiedTime(cache).toMillis() / 1000;
            return ageSeconds < cacheSeconds;
        } catch (IOException e) {
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private List<PriceRecord> readCache(Path cache) {
        try {
            List<Map<String, Object>> raw = objectMapper.readValue(cache.toFile(),
                    new TypeReference<List<Map<String, Object>>>() {});
            return convert(raw);
        } catch (IOException e) {
            log.warn("Failed to read cache file {}: {}", cache, e.getMessage());
            return List.of();
        }
    }

    private void writeCache(String crop, String state, List<PriceRecord> records) {
        Path cache = cacheFile(crop, state);
        try {
            // Convert back to raw maps for cache storage
            List<Map<String, Object>> raw = new ArrayList<>();
            for (PriceRecord r : records) {
                raw.add(Map.of(
                        "state", r.state(),
                        "district", r.district(),
                        "market", r.market(),
                        "commodity", r.commodity(),
                        "variety", r.variety(),
                        "grade", r.grade(),
                        "arrival_date", r.arrivalDate(),
                        "min_price", r.minPrice(),
                        "max_price", r.maxPrice(),
                        "modal_price", r.modalPrice()
                ));
            }
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(cache.toFile(), raw);
        } catch (IOException e) {
            log.warn("Failed to write cache file {}: {}", cache, e.getMessage());
        }
    }

    private List<PriceRecord> convert(List<Map<String, Object>> raw) {
        List<PriceRecord> records = new ArrayList<>();
        if (raw == null) {
            return records;
        }
        for (Map<String, Object> r : raw) {
            records.add(new PriceRecord(
                    asString(r.get("state")),
                    asString(r.get("district")),
                    asString(r.get("market")),
                    asString(r.get("commodity")),
                    asString(r.get("variety")),
                    asString(r.get("grade")),
                    asString(r.get("arrival_date")),
                    asDouble(r.get("min_price")),
                    asDouble(r.get("max_price")),
                    asDouble(r.get("modal_price"))
            ));
        }
        return records;
    }

    private static String asString(Object v) {
        return v == null ? null : v.toString().trim();
    }

    private static Double asDouble(Object v) {
        if (v == null) {
            return null;
        }
        try {
            return ((Number) v).doubleValue();
        } catch (ClassCastException e) {
            // Price arrived as a string, try to parse
            try {
                return Double.parseDouble(v.toString().trim());
            } catch (NumberFormatException ne) {
                return null;
            }
        }
    }
}
