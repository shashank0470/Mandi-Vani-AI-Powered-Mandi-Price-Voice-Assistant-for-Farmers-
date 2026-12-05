package com.example.mandi.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory price history for trend analysis.
 *
 * Stores observed price points (crop + mandi + modal price + date) and computes
 * simple trends: "up", "down", "stable" vs the previous recorded date.
 *
 * In production, this should be backed by a database (PostgreSQL/MySQL) with
 * a scheduled job that snapshots Agmarknet prices daily.
 */
@Service
public class PriceHistoryService {

    private static final Logger log = LoggerFactory.getLogger(PriceHistoryService.class);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Key: crop|mandi -> list of (date, modalPrice)
    private final Map<String, List<PricePoint>> history = new HashMap<>();

    private record PricePoint(LocalDate date, Double modalPrice) {
    }

    /**
     * Record an observed price point.
     */
    public synchronized void recordPricePoint(String crop, String mandi, Double modalPrice, String arrivalDate) {
        if (crop == null || mandi == null || modalPrice == null) {
            return;
        }
        LocalDate date;
        if (arrivalDate == null || arrivalDate.isBlank()) {
            date = LocalDate.now();
        } else {
            try {
                date = LocalDate.parse(arrivalDate, DATE_FMT);
            } catch (Exception e) {
                date = LocalDate.now();
            }
        }
        String key = crop.strip().toLowerCase() + "|" + mandi.strip().toLowerCase();
        history.computeIfAbsent(key, k -> Collections.synchronizedList(new ArrayList<>()))
                .add(new PricePoint(date, modalPrice));
        // Keep only last 60 points per key
        List<PricePoint> list = history.get(key);
        if (list.size() > 60) {
            list.subList(0, list.size() - 60).clear();
        }
    }

    /**
     * Compute trend for a crop at a mandi.
     * Returns: "up", "down", "stable", or "no_history"
     */
    public synchronized String computeTrend(String crop, String mandi) {
        if (crop == null || mandi == null) {
            return "no_history";
        }
        String key = crop.strip().toLowerCase() + "|" + mandi.strip().toLowerCase();
        List<PricePoint> list = history.get(key);
        if (list == null || list.size() < 2) {
            return "no_history";
        }
        // Sort by date ascending
        List<PricePoint> sorted = new ArrayList<>(list);
        sorted.sort((a, b) -> a.date().compareTo(b.date()));

        PricePoint latest = sorted.get(sorted.size() - 1);
        PricePoint previous = sorted.get(sorted.size() - 2);

        if (latest.modalPrice() == null || previous.modalPrice() == null) {
            return "no_history";
        }

        double diff = latest.modalPrice() - previous.modalPrice();
        double pct = previous.modalPrice() == 0 ? 0 : (diff / previous.modalPrice()) * 100.0;

        if (Math.abs(pct) < 2.0) {
            return "stable";
        }
        return diff > 0 ? "up" : "down";
    }

    /**
     * Get recent history for a crop+mandi (last N points).
     */
    public synchronized List<Map<String, Object>> getHistory(String crop, String mandi, int limit) {
        if (crop == null || mandi == null) {
            return List.of();
        }
        String key = crop.strip().toLowerCase() + "|" + mandi.strip().toLowerCase();
        List<PricePoint> list = history.get(key);
        if (list == null || list.isEmpty()) {
            return List.of();
        }
        List<PricePoint> sorted = new ArrayList<>(list);
        sorted.sort((a, b) -> b.date().compareTo(a.date())); // newest first
        int n = Math.min(limit, sorted.size());
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            PricePoint p = sorted.get(i);
            Map<String, Object> entry = new HashMap<>();
            entry.put("date", p.date().format(DateTimeFormatter.ofPattern("dd MMM")));
            entry.put("modal_price", p.modalPrice());
            result.add(entry);
        }
        return result;
    }

    public synchronized void clear() {
        history.clear();
    }
}
