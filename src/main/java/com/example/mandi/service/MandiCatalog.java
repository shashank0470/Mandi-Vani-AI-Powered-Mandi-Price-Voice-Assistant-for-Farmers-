package com.example.mandi.service;

import com.example.mandi.model.Mandi;
import com.example.mandi.model.PriceRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads {@code mandis.json} and {@code saved-records.json} from the classpath at startup.
 * Provides market-to-catalog resolution by exact name, alias substring, or district fallback.
 */
@Component
public class MandiCatalog {

    private final ObjectMapper objectMapper;
    private final Map<String, Mandi> mandis = new LinkedHashMap<>();
    private final Map<String, List<PriceRecord>> savedByCrop = new LinkedHashMap<>();

    @Autowired
    public MandiCatalog(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() throws Exception {
        loadMandis();
        loadSavedRecords();
    }

    private void loadMandis() throws Exception {
        try (InputStream is = new ClassPathResource("mandis.json").getInputStream()) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> list = objectMapper.readValue(is, List.class);
            for (Map<String, Object> m : list) {
                String name = asString(m.get("name"));
                double lat = asDouble(m.get("lat"));
                double lon = asDouble(m.get("lon"));
                String district = asString(m.get("district"));
                @SuppressWarnings("unchecked")
                List<String> aliases = (List<String>) m.getOrDefault("aliases", List.of(name.toLowerCase()));
                mandis.put(name, new Mandi(name, lat, lon, district, aliases));
            }
        }
    }

    private void loadSavedRecords() throws Exception {
        try (InputStream is = new ClassPathResource("saved-records.json").getInputStream()) {
            @SuppressWarnings("unchecked")
            Map<String, List<Map<String, Object>>> root = objectMapper.readValue(is, Map.class);
            for (Map.Entry<String, List<Map<String, Object>>> e : root.entrySet()) {
                String crop = e.getKey();
                List<PriceRecord> records = new ArrayList<>();
                for (Map<String, Object> r : e.getValue()) {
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
                savedByCrop.put(crop, records);
            }
        }
    }

    public Map<String, Mandi> mandis() {
        return Collections.unmodifiableMap(mandis);
    }

    public List<String> names() {
        List<String> n = new ArrayList<>(mandis.keySet());
        Collections.sort(n);
        return n;
    }

    public Mandi get(String name) {
        return mandis.get(name);
    }

    /**
     * Resolve a market name from Agmarknet records to a catalog mandi.
     * Resolution order:
     *  1. Exact name match (case-insensitive, trimmed)
     *  2. Alias substring match
     *  3. District match (if market contains district name)
     * Returns null if no match found.
     */
    public Mandi resolveMarket(String marketName) {
        if (marketName == null) {
            return null;
        }
        String text = marketName.trim().toLowerCase();

        // 1. Exact name match
        for (Mandi m : mandis.values()) {
            if (m.name().toLowerCase().equals(text)) {
                return m;
            }
        }

        // 2. Alias substring match
        for (Mandi m : mandis.values()) {
            for (String alias : m.aliases()) {
                if (text.contains(alias.toLowerCase().trim())) {
                    return m;
                }
            }
        }

        // 3. District-based fallback: if market name contains a district name
        for (Mandi m : mandis.values()) {
            String district = m.district();
            if (district != null && text.contains(district.toLowerCase())) {
                return m;
            }
        }

        return null;
    }

    /**
     * Saved records for a crop, filtered by exact crop name (case-insensitive, trimmed).
     * Keeps "Sweet Potato" out of "Potato" answers.
     */
    public List<PriceRecord> savedRecords(String crop) {
        String key = crop == null ? "" : crop.strip().toLowerCase();
        List<PriceRecord> all = savedByCrop.getOrDefault(key, List.of());
        if (all.isEmpty()) {
            // Try case-insensitive key lookup
            for (Map.Entry<String, List<PriceRecord>> e : savedByCrop.entrySet()) {
                if (e.getKey().toLowerCase().equals(key)) {
                    all = e.getValue();
                    break;
                }
            }
        }
        List<PriceRecord> filtered = new ArrayList<>();
        for (PriceRecord r : all) {
            String c = r.commodity() == null ? "" : r.commodity().strip();
            if (c.toLowerCase().equals(key)) {
                filtered.add(r);
            }
        }
        return List.copyOf(filtered);
    }

    public List<String> cropsWithData() {
        return new ArrayList<>(savedByCrop.keySet());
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
        } catch (Exception e) {
            try {
                return Double.parseDouble(v.toString().trim());
            } catch (Exception ex) {
                return null;
            }
        }
    }
}
