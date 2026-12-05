package com.example.mandi.service;

import com.example.mandi.model.Mandi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Matches spoken crop and mandi names in English, Hindi and Marathi.
 * Port of matcher.py: exact substring match first, then fuzzy matching at 0.8 similarity,
 * plus haversine distance between mandis.
 */
@Service
public class MatcherService {

    // Official commodity name -> spoken variations (English, Hindi, Marathi)
    // Insertion order matters for tie-breaking in fuzzy matching.
    private static final Map<String, List<String>> COMMODITIES = new LinkedHashMap<>() {
        {
            put("Onion", List.of("onion", "pyaaz", "pyaz", "pyaj", "kanda", "प्याज", "कांदा"));
            put("Tomato", List.of("tomato", "tamatar", "tamater", "टमाटर", "टोमॅटो"));
            put("Potato", List.of("potato", "aloo", "batata", "आलू", "बटाटा"));
            put("Brinjal", List.of("brinjal", "baingan", "vangi", "बैंगन", "वांगी"));
            put("Cabbage", List.of("cabbage", "patta gobhi", "kobi", "पत्ता गोभी", "कोबी"));
        }
    };

    private final Map<String, Mandi> mandis;
    private final Map<String, List<String>> mandiAliases;

    @Autowired
    public MatcherService(MandiCatalog catalog) {
        this.mandis = catalog.mandis();
        Map<String, List<String>> aliases = new LinkedHashMap<>();
        for (Map.Entry<String, Mandi> e : mandis.entrySet()) {
            aliases.put(e.getKey(), e.getValue().aliases());
        }
        this.mandiAliases = Map.copyOf(aliases);
    }

    /**
     * Match a crop name from free text. Exact substring match first, then fuzzy per-word
     * at 0.8 similarity. Returns the canonical commodity name or null.
     */
    public String findCommodity(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return find(text, COMMODITIES);
    }

    /**
     * Normalizes text for robust matching across Indian languages.
     * Applies Unicode NFC normalization so that composed and decomposed
     * Devanagari characters match correctly. Case-insensitive for Latin text only.
     */
    private static String normalizeText(String s) {
        if (s == null) {
            return "";
        }
        String n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFC);
        // Case-insensitive for ASCII/Latin only; Devanagari is unaffected by toLowerCase
        return n.toLowerCase(Locale.ROOT);
    }

    /**
     * Match ALL crop names mentioned in free text, in order of first mention.
     * Exact substring match is position-ordered (the crop whose alias appears first in the
     * sentence comes first); fuzzy per-word matching is the fallback.
     * Use this when a farmer asks for several vegetables at once, e.g.
     * "potato, tomato and cabbage in Pune".
     */
    public List<String> findAllCommodities(String text) {
        if (text == null) {
            return List.of();
        }
        String normalized = normalizeText(text);

        // 1. Exact substring matches, ordered by first occurrence position in the sentence.
        List<Map.Entry<String, Integer>> positioned = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : COMMODITIES.entrySet()) {
            int firstPos = Integer.MAX_VALUE;
            for (String alias : e.getValue()) {
                String normalizedAlias = normalizeText(alias);
                int pos = normalized.indexOf(normalizedAlias);
                if (pos >= 0 && pos < firstPos) {
                    firstPos = pos;
                }
            }
            if (firstPos != Integer.MAX_VALUE) {
                positioned.add(new java.util.AbstractMap.SimpleEntry<>(e.getKey(), firstPos));
            }
        }
        positioned.sort(Map.Entry.comparingByValue());

        List<String> found = new ArrayList<>();
        for (var entry : positioned) {
            if (!found.contains(entry.getKey())) {
                found.add(entry.getKey());
            }
        }
        if (!found.isEmpty()) {
            return found;
        }

        // 2. Fuzzy fallback per word (text order), deduplicated.
        Map<String, String> allAliases = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : COMMODITIES.entrySet()) {
            for (String alias : e.getValue()) {
                allAliases.put(normalizeText(alias), e.getKey());
            }
        }
        List<String> fuzzyFound = new ArrayList<>();
        for (String word : normalized.split("\\s+")) {
            word = strip(word, ".,?!।");
            if (word.isEmpty()) {
                continue;
            }
            String match = closeMatch(word, allAliases.keySet(), 0.8);
            if (match != null) {
                String crop = allAliases.get(match);
                if (!fuzzyFound.contains(crop)) {
                    fuzzyFound.add(crop);
                }
            }
        }
        return fuzzyFound;
    }

    /**
     * Match a mandi name from free text. Exact substring match first, then fuzzy per-word
     * at 0.8 similarity. Returns the canonical mandi name or null.
     */
    public String findMandi(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return find(text, mandiAliases);
    }

    private static String find(String text, Map<String, List<String>> table) {
        String normalized = normalizeText(text);
        // 1. Exact substring match (case-insensitive), table insertion order decides ties.
        for (Map.Entry<String, List<String>> e : table.entrySet()) {
            for (String alias : e.getValue()) {
                if (normalized.contains(normalizeText(alias))) {
                    return e.getKey();
                }
            }
        }
        // 2. Fuzzy match on each word as a fallback.
        Map<String, String> allAliases = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : table.entrySet()) {
            for (String alias : e.getValue()) {
                allAliases.put(normalizeText(alias), e.getKey());
            }
        }
        for (String word : normalized.split("\\s+")) {
            word = strip(word, ".,?!।");
            if (word.isEmpty()) {
                continue;
            }
            String match = closeMatch(word, allAliases.keySet(), 0.8);
            if (match != null) {
                return allAliases.get(match);
            }
        }
        return null;
    }

    private static String strip(String s, String chars) {
        int start = 0;
        while (start < s.length() && chars.indexOf(s.charAt(start)) >= 0) {
            start++;
        }
        int end = s.length();
        while (end > start && chars.indexOf(s.charAt(end - 1)) >= 0) {
            end--;
        }
        return s.substring(start, end);
    }

    private static String closeMatch(String word, Iterable<String> possibilities, double cutoff) {
        String best = null;
        double bestScore = cutoff;
        for (String possibility : possibilities) {
            double score = ratio(word, possibility);
            if (score > bestScore) {
                bestScore = score;
                best = possibility;
            }
        }
        return best;
    }

    // difflib SequenceMatcher ratio: 2 * M / T, with M from longest common subsequence.
    private static double ratio(String a, String b) {
        if (a.isEmpty() && b.isEmpty()) {
            return 1.0;
        }
        int m = lcsLength(a, b);
        return 2.0 * m / (a.length() + b.length());
    }

    private static int lcsLength(String a, String b) {
        int m = a.length();
        int n = b.length();
        int[] prev = new int[n + 1];
        int[] cur = new int[n + 1];
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    cur[j] = prev[j - 1] + 1;
                } else {
                    cur[j] = Math.max(prev[j], cur[j - 1]);
                }
            }
            int[] tmp = prev;
            prev = cur;
            cur = tmp;
        }
        return prev[n];
    }

    /**
     * Straight-line distance in km between two mandis (haversine formula).
     */
    public double kmBetween(Mandi a, Mandi b) {
        double r = 6371;
        double lat1 = Math.toRadians(a.lat());
        double lat2 = Math.toRadians(b.lat());
        double dlat = lat2 - lat1;
        double dlon = Math.toRadians(b.lon() - a.lon());
        double h = Math.sin(dlat / 2) * Math.sin(dlat / 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dlon / 2) * Math.sin(dlon / 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }

    public List<String> mandiNames() {
        return new ArrayList<>(mandis.keySet());
    }
}
