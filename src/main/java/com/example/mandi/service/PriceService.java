package com.example.mandi.service;

import com.example.mandi.model.Mandi;
import com.example.mandi.model.PriceRecord;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Core pricing logic for Mandi Vani.
 *
 * Responsibilities:
 *  - Resolve crop and mandi from free-text queries (single or multi-crop)
 *  - Fetch price records (live API or saved snapshot)
 *  - Keep the latest price per mandi per crop
 *  - Filter mandis by distance from a base town
 *  - Pick the best (highest modal price) mandi
 *  - Compute price trends vs cached history
 *  - Build localized replies in English, Hindi, Marathi
 *
 * No business logic lives in the controller; everything is here.
 */
@Service
public class PriceService {

    private static final Logger log = LoggerFactory.getLogger(PriceService.class);

    private record Messages(String noCrop, String noKey, String noData, String noMandi, String price) {}

    private record MultiMessages(String ok, String noData, String noMandi) {}

    private static final Map<String, Messages> REPLIES = new LinkedHashMap<>() {
        {
            put("en", new Messages(
                    "I did not catch the crop name. Please say it again.",
                    "The data.gov.in API key is not set. Please contact support.",
                    "Sorry, today's price data is not available for {crop}.",
                    "Sorry, today's {crop} price is not available for {mandi}.",
                    "{market} mandi {crop} price: Rs {modal} per quintal "
                            + "(min {min}, max {max}), data date {date}. "
                            + "Best nearby: {best} at Rs {best_modal}, {km} km from {base}."));
            put("hi", new Messages(
                    "फसल का नाम समझ नहीं आया। कृपया दोबारा बोलिए।",
                    "data.gov.in की API key सेट नहीं है। कृपया सहायता से संपर्क करें।",
                    "माफ़ कीजिए, {crop} का आज का भाव उपलब्ध नहीं है।",
                    "माफ़ कीजिए, {mandi} में {crop} का आज का भाव उपलब्ध नहीं है।",
                    "{market} मंडी में {crop} का भाव: रु {modal} प्रति क्विंटल "
                            + "(न्यूनतम {min}, अधिकतम {max}), डेटा तारीख {date}। आसपास सबसे अच्छा भाव: {best} में रु {best_modal}, {base} से {km} किमी।"));
            put("mr", new Messages(
                    "पिकाचे नाव समजले नाही. कृपया पुन्हा सांगा.",
                    "data.gov.in ची API key सेट केलेली नाही. कृपया सहायता से संपर्क साधा.",
                    "क्षमस्व, {crop} चा आजचा भाव उपलब्ध नाही.",
                    "क्षमस्व, {mandi} येथे {crop} चा आजचा भाव उपलब्ध नाही.",
                    "{market} बाजारात {crop} चा भाव: रु {modal} प्रति क्विंटल "
                            + "(किमान {min}, कमाल {max}), डेटा तारीख {date}. "
                            + "जवळचा सर्वोत्तम भाव: {best} येथे रु {best_modal}, {base} पासून {km} किमी."));
        }
    };

    private static final Map<String, MultiMessages> MULTI_REPLIES = new LinkedHashMap<>() {
        {
            put("en", new MultiMessages(
                    "{crop} at {market}: Rs {modal}/quintal (min {min}, max {max}), data date {date}. Best nearby: {best} at Rs {best_modal}, {km} km from {base}.",
                    "{crop}: no price data available.",
                    "{mandi}: {crop} price not available today."));
            put("hi", new MultiMessages(
                    "{crop} का भाव {market} मंडी में: रु {modal} प्रति क्विंटल (न्यूनतम {min}, अधिकतम {max}), डेटा तारीख {date}. आसपास सर्वोत्तम: {best} में रु {best_modal}, {base} से {km} किमी।",
                    "{crop}: आज का भाव उपलब्ध नहीं है।",
                    "{mandi} में {crop} का आज का भाव उपलब्ध नहीं है।"));
            put("mr", new MultiMessages(
                    "{crop} चा भाव {market} बाजारात: रु {modal} प्रति क्विंटल (किमान {min}, कमाल {max}), डेटा तारीख {date}. जवळचा सर्वोत्तम: {best} येथे रु {best_modal}, {base} पासून {km} किमी।",
                    "{crop}: आजचा भाव उपलब्ध नाही.",
                    "{mandi} येथे {crop} चा आजचा भाव उपलब्ध नाही."));
        }
    };

    private final AgmarknetService agmarknet;
    private final MandiCatalog catalog;
    private final MatcherService matcher;
    private final PriceHistoryService history;
    private final HardcodedPriceService hardcodedPriceService;

    @Value("${DATA_GOV_API_KEY:}")
    private String apiKey;

    @Value("${mandi.use-hardcoded-data:false}")
    private boolean useHardcodedData;

    @Value("${mandi.app.default-base:Pune}")
    private String defaultBase;

    @Value("${mandi.app.default-max-km:50}")
    private double defaultMaxKm;

    @Value("${mandi.app.max-crops-per-query:5}")
    private int maxCropsPerQuery;

    @Value("${mandi.use-saved-data:true}")
    private boolean useSavedData;

    @Value("${mandi.api.state:Maharashtra}")
    private String defaultState;

    public PriceService(AgmarknetService agmarknet, MandiCatalog catalog,
                        MatcherService matcher, PriceHistoryService history,
                        HardcodedPriceService hardcodedPriceService) {
        this.agmarknet = agmarknet;
        this.catalog = catalog;
        this.matcher = matcher;
        this.history = history;
        this.hardcodedPriceService = hardcodedPriceService;
    }

    /* ========================================================================
       SINGLE-CROP QUERY (existing behaviour preserved)
       ======================================================================== */

    public AskOutcome ask(String text, String lang, String base, Double maxKm, String state) {
        Messages msg = resolveMessages(lang);

        String crop = matcher.findCommodity(text);
        if (crop == null) {
            return outcome(msg.noCrop, "no_crop", null, null, null, null, null, null, null, null, null, null, null);
        }

        String resolvedState = (state == null || state.isBlank()) ? defaultState : state;
        Mandi baseMandi = resolveBaseMandi(base);
        double maxDistance = maxKm == null ? defaultMaxKm : maxKm;

        return evaluateCrop(crop, text, baseMandi, maxDistance, msg, base == null ? defaultBase : base, resolvedState);
    }

    /* ========================================================================
       MULTI-CROP QUERY (batch)
       ======================================================================== */

    public BatchAskOutcome askMulti(String text, String lang, String base, Double maxKm, String state) {
        Messages msg = resolveMessages(lang);

        List<String> crops = matcher.findAllCommodities(text);
        if (crops.isEmpty()) {
            return batchOutcome(msg.noCrop, "no_crop", List.of(), base == null ? defaultBase : base);
        }
        if (crops.size() > maxCropsPerQuery) {
            log.info("Trimming {} crops to max {}", crops.size(), maxCropsPerQuery);
            crops = crops.subList(0, maxCropsPerQuery);
        }

        String resolvedState = (state == null || state.isBlank()) ? defaultState : state;
        Mandi baseMandi = resolveBaseMandi(base);
        double maxDistance = maxKm == null ? defaultMaxKm : maxKm;
        String resolvedBase = base == null ? defaultBase : base;

        List<AskOutcome> results = new ArrayList<>();
        for (String crop : crops) {
            results.add(evaluateCrop(crop, text, baseMandi, maxDistance, msg, resolvedBase, resolvedState));
        }

        String combinedReply = buildMultiReply(results, msg);
        String status = computeBatchStatus(results);

        return new BatchAskOutcome(status, combinedReply, results, resolvedBase);
    }

    /* ========================================================================
       SHARED PER-CROP EVALUATION
       ======================================================================== */

    private AskOutcome evaluateCrop(String crop, String text, Mandi baseMandi, double maxDistance,
                                    Messages msg, String base, String state) {
        List<PriceRecord> records;
        try {
            if (useHardcodedData) {
                records = hardcodedPriceService.getHardcodedRecords(crop);
                log.info("Using hardcoded data for crop: {} ({} records)", crop, records.size());
            } else {
                records = agmarknet.fetchPrices(crop, state);
            }
        } catch (Exception e) {
            log.error("API error for crop {}: {}", crop, e.getMessage(), e);
            // Fallback to hardcoded data if available
            if (hardcodedPriceService.isEnabled()) {
                records = hardcodedPriceService.getHardcodedRecords(crop);
                log.info("Falling back to hardcoded data for crop: {} ({} records)", crop, records.size());
            } else {
                return noData(msg, crop);
            }
        }

        if (records.isEmpty()) {
            // Try hardcoded fallback if API returned empty
            if (hardcodedPriceService.isEnabled()) {
                records = hardcodedPriceService.getHardcodedRecords(crop);
                log.info("Falling back to hardcoded data (API empty) for crop: {} ({} records)", crop, records.size());
            } else {
                return noData(msg, crop);
            }
        }

        Map<String, PriceRecord> latest = latestPerMarket(records);
        if (latest.isEmpty()) {
            return noData(msg, crop);
        }

        String named = matcher.findMandi(text);

        List<Nearby> nearby = new ArrayList<>();
        for (Map.Entry<String, PriceRecord> e : latest.entrySet()) {
            String name = e.getKey();
            Mandi m = catalog.resolveMarket(name);
            if (m == null) {
                continue; // market not in catalogue — skip gracefully
            }
            double km = matcher.kmBetween(baseMandi, m);
            if (km <= maxDistance || (named != null && named.equals(name))) {
                nearby.add(new Nearby(name, km, e.getValue(), m));
            }
        }

        if (nearby.isEmpty()) {
            return noData(msg, crop);
        }

        Nearby best = pickBest(nearby);

        String targetName;
        PriceRecord targetRecord;
        if (named != null) {
            if (!latest.containsKey(named)) {
                return outcome(format(msg.noMandi, Map.of("crop", crop, "mandi", named)),
                        "no_mandi", crop, named, null, null, null, null, null, null, null, null, base);
            }
            targetName = named;
            targetRecord = latest.get(named);
        } else {
            targetName = best.name();
            targetRecord = best.record();
        }

        // Record price point for trend analysis
        history.recordPricePoint(crop, targetName, targetRecord.modalPrice(), targetRecord.arrivalDate());

        String reply = format(msg.price, Map.of(
                "market", targetName,
                "crop", crop,
                "modal", num(targetRecord.modalPrice()),
                "min", num(targetRecord.minPrice()),
                "max", num(targetRecord.maxPrice()),
                "date", targetRecord.arrivalDate() == null ? "" : targetRecord.arrivalDate(),
                "best", best.name(),
                "best_modal", num(best.record().modalPrice()),
                "km", String.valueOf(Math.round(best.km())),
                "base", base
        ));

        // Compute trend
        String trend = history.computeTrend(crop, targetName);

        return outcome(reply, "ok", crop, targetName,
                targetRecord.modalPrice(), targetRecord.minPrice(), targetRecord.maxPrice(),
                targetRecord.arrivalDate(), best.name(), best.record().modalPrice(),
                (int) Math.round(best.km()), base, trend);
    }

    /* ========================================================================
       HELPERS
       ======================================================================== */

    private Messages resolveMessages(String lang) {
        if (lang == null || lang.isBlank()) {
            return REPLIES.get("en");
        }
        return REPLIES.getOrDefault(lang.toLowerCase(), REPLIES.get("en"));
    }

    private MultiMessages resolveMultiMessages(String lang) {
        if (lang == null || lang.isBlank()) {
            return MULTI_REPLIES.get("en");
        }
        return MULTI_REPLIES.getOrDefault(lang.toLowerCase(), MULTI_REPLIES.get("en"));
    }

    private Mandi resolveBaseMandi(String base) {
        String resolved = base;
        if (resolved == null || !catalog.mandis().containsKey(resolved)) {
            resolved = defaultBase;
        }
        Mandi m = catalog.get(resolved);
        if (m == null) {
            // Fallback to first available mandi
            m = catalog.mandis().values().iterator().next();
        }
        return m;
    }

    private boolean mandiUseSavedData() {
        return useSavedData;
    }

    private Nearby pickBest(List<Nearby> nearby) {
        Nearby best = null;
        for (Nearby n : nearby) {
            if (best == null || price(n.record()) > price(best.record())) {
                best = n;
            }
        }
        return best;
    }

    private Map<String, PriceRecord> latestPerMarket(List<PriceRecord> records) {
        Map<String, PriceRecord> latest = new LinkedHashMap<>();
        for (PriceRecord record : records) {
            Mandi m = catalog.resolveMarket(record.market());
            if (m == null) {
                continue;
            }
            String name = m.name();
            PriceRecord current = latest.get(name);
            if (current == null || date(record).isAfter(date(current))
                    || (date(record).isEqual(date(current))
                            && record.modalPrice() != null
                            && current.modalPrice() != null
                            && record.modalPrice() > current.modalPrice())) {
                latest.put(name, record);
            }
        }
        return latest;
    }

    private String buildMultiReply(List<AskOutcome> results, Messages msg) {
        // Determine the language key from the matched Messages bundle
        String langKey = "en";
        for (String key : REPLIES.keySet()) {
            if (REPLIES.get(key).equals(msg)) {
                langKey = key;
                break;
            }
        }
        MultiMessages mm = resolveMultiMessages(langKey);

        String joiner = "hi".equals(langKey) || "mr".equals(langKey) ? "। " : ". ";
        List<String> lines = new ArrayList<>();
        for (AskOutcome r : results) {
            if ("ok".equals(r.status())) {
                lines.add(format(mm.ok(), Map.of(
                        "crop", r.crop(),
                        "market", r.market(),
                        "modal", num(r.modalPrice()),
                        "min", num(r.minPrice()),
                        "max", num(r.maxPrice()),
                        "date", r.arrivalDate() == null ? "" : r.arrivalDate(),
                        "best", r.bestMandi(),
                        "best_modal", num(r.bestModal()),
                        "km", r.bestKm() == null ? "" : String.valueOf(r.bestKm()),
                        "base", r.base()
                )));
            } else if ("no_mandi".equals(r.status())) {
                lines.add(format(mm.noMandi(), Map.of(
                        "crop", r.crop(),
                        "mandi", r.market()
                )));
            } else {
                lines.add(format(mm.noData(), Map.of("crop", r.crop())));
            }
        }
        return String.join(joiner, lines);
    }

    private String computeBatchStatus(List<AskOutcome> results) {
        boolean anyOk = results.stream().anyMatch(r -> "ok".equals(r.status()));
        boolean anyNoKey = results.stream().anyMatch(r -> "no_key".equals(r.status()));
        if (anyNoKey) {
            return "no_key";
        }
        if (anyOk) {
            return results.stream().allMatch(r -> "ok".equals(r.status())) ? "ok" : "partial";
        }
        return "no_data";
    }

    private AskOutcome noData(Messages msg, String crop) {
        return outcome(format(msg.noData, Map.of("crop", crop)), "no_data",
                crop, null, null, null, null, null, null, null, null, null, null);
    }

    private BatchAskOutcome batchOutcome(String reply, String status,
                                         List<AskOutcome> results, String base) {
        return new BatchAskOutcome(status, reply, results, base);
    }

    private AskOutcome outcome(String reply, String status,
                               String crop, String market,
                               Double modalPrice, Double minPrice, Double maxPrice,
                               String arrivalDate, String bestMandi, Double bestModal,
                               Integer bestKm, String base, String trend) {
        return new AskOutcome(reply, status, crop, market, modalPrice, minPrice, maxPrice,
                arrivalDate, bestMandi, bestModal, bestKm, base, trend);
    }

    private static double price(PriceRecord r) {
        return r.modalPrice() == null ? 0 : r.modalPrice();
    }

    private static String num(Number n) {
        if (n == null) {
            return "";
        }
        double d = n.doubleValue();
        if (d == Math.floor(d) && !Double.isInfinite(d)) {
            return String.valueOf((long) d);
        }
        return String.valueOf(d);
    }

    private static LocalDate date(PriceRecord r) {
        String s = r.arrivalDate();
        if (s == null || s.isBlank()) {
            return LocalDate.MIN;
        }
        try {
            return LocalDate.parse(s, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        } catch (Exception e) {
            return LocalDate.MIN;
        }
    }

    private static String format(String template, Map<String, String> values) {
        String result = template;
        for (Map.Entry<String, String> e : values.entrySet()) {
            result = result.replace("{" + e.getKey() + "}", e.getValue() == null ? "" : e.getValue());
        }
        return result;
    }

    /* ========================================================================
       RESPONSE RECORDS
       ======================================================================== */

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AskOutcome(
            @JsonProperty("reply") String reply,
            @JsonProperty("status") String status,
            @JsonProperty("crop") String crop,
            @JsonProperty("market") String market,
            @JsonProperty("modal_price") Double modalPrice,
            @JsonProperty("min_price") Double minPrice,
            @JsonProperty("max_price") Double maxPrice,
            @JsonProperty("arrival_date") String arrivalDate,
            @JsonProperty("best_mandi") String bestMandi,
            @JsonProperty("best_modal") Double bestModal,
            @JsonProperty("best_km") Integer bestKm,
            @JsonProperty("base") String base,
            @JsonProperty("trend") String trend
    ) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record BatchAskOutcome(
            @JsonProperty("status") String status,
            @JsonProperty("reply") String reply,
            @JsonProperty("results") List<AskOutcome> results,
            @JsonProperty("base") String base
    ) {
    }

    /**
     * Delegate: all mandi names (for /api/mandis).
     */
    public List<String> catalogNames() {
        return catalog.names();
    }

    /**
     * Delegate: crops that have saved data (for /api/crops).
     */
    public List<String> cropsWithData() {
        return catalog.cropsWithData();
    }

    private record Nearby(String name, double km, PriceRecord record, Mandi mandi) {
    }
}
