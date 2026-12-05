package com.example.mandi.controller;

import com.example.mandi.model.AskRequest;
import com.example.mandi.service.HardcodedPriceService;
import com.example.mandi.service.PriceService;
import com.example.mandi.service.StateTownCommodityService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Handles HTTP endpoints for Mandi Vani price queries.
 * All business logic lives in PriceService.
 */
@RestController
@RequestMapping("/api")
@Validated
public class AskController {

    private final PriceService priceService;
    private final HardcodedPriceService hardcodedPriceService;
    private final StateTownCommodityService stateTownCommodityService;

    @Autowired
    public AskController(PriceService priceService,
                         HardcodedPriceService hardcodedPriceService,
                         StateTownCommodityService stateTownCommodityService) {
        this.priceService = priceService;
        this.hardcodedPriceService = hardcodedPriceService;
        this.stateTownCommodityService = stateTownCommodityService;
    }

    /**
     * GET /api/mandis — JSON array of mandi names, sorted alphabetically.
     */
    @GetMapping("/mandis")
    public ResponseEntity<List<String>> mandis() {
        return ResponseEntity.ok(priceService.catalogNames());
    }

    /**
     * GET /api/crops — crops that have data available.
     */
    @GetMapping("/crops")
    public ResponseEntity<List<String>> crops() {
        return ResponseEntity.ok(priceService.cropsWithData());
    }

    /**
     * GET /api/examples — Example farmer questions by language.
     * Returns { "en": [...], "hi": [...], "mr": [...] }
     */
    @GetMapping("/examples")
    public ResponseEntity<Map<String, List<String>>> examples() {
        return ResponseEntity.ok(hardcodedPriceService.getExampleQuestions());
    }

    /**
     * GET /api/states — List of all states.
     */
    @GetMapping("/states")
    public ResponseEntity<List<String>> states() {
        return ResponseEntity.ok(stateTownCommodityService.getStates());
    }

    /**
     * GET /api/districts/{state} — Districts for a state.
     */
    @GetMapping("/districts/{state}")
    public ResponseEntity<List<String>> districts(@PathVariable String state) {
        return ResponseEntity.ok(stateTownCommodityService.getDistrictsForState(state));
    }

    /**
     * GET /api/markets/{state}/{district} — Markets (towns) for a state+district.
     */
    @GetMapping("/markets/{state}/{district}")
    public ResponseEntity<List<String>> markets(
            @PathVariable String state,
            @PathVariable String district) {
        return ResponseEntity.ok(stateTownCommodityService.getMarketsForDistrict(state, district));
    }

    /**
     * GET /api/commodities/{state} — Commodities (vegetables) for a state.
     */
    @GetMapping("/commodities/{state}")
    public ResponseEntity<List<String>> commodities(@PathVariable String state) {
        return ResponseEntity.ok(stateTownCommodityService.getCommoditiesForState(state));
    }

    /**
     * GET /api/translate/state/{state}?lang=en|hi|mr — Translated state name.
     */
    @GetMapping("/translate/state/{state}")
    public ResponseEntity<String> translateState(
            @PathVariable String state,
            @RequestParam(defaultValue = "en") String lang) {
        return ResponseEntity.ok(stateTownCommodityService.translateState(state, lang));
    }

    /**
     * GET /api/translate/commodity/{commodity}?lang=en|hi|mr — Translated commodity name.
     */
    @GetMapping("/translate/commodity/{commodity}")
    public ResponseEntity<String> translateCommodity(
            @PathVariable String commodity,
            @RequestParam(defaultValue = "en") String lang) {
        return ResponseEntity.ok(stateTownCommodityService.translateCommodity(commodity, lang));
    }

    /**
     * POST /api/ask — Single crop price query.
     * Body: { "text": "...", "lang": "en", "base": "Pune", "max_km": 50, "state": "Gujarat" }
     * Also supports GET query params for browser testing:
     * GET /api/ask?text=onion+price+Pune&lang=en&base=Pune&max_km=50&state=Gujarat
     */
    @PostMapping("/ask")
    public ResponseEntity<PriceService.AskOutcome> ask(@Valid @RequestBody AskRequest request) {
        String text = request.text() == null ? "" : request.text();
        String lang = request.lang();
        if (lang == null || lang.isBlank()) {
            lang = "en";
        }
        String base = request.base();
        if (base == null || base.isBlank()) {
            base = "Pune";
        }
        Double maxKm = request.maxKm();
        if (maxKm == null) {
            maxKm = 50.0;
        }
        String state = request.state();
        return ResponseEntity.ok(priceService.ask(text, lang, base, maxKm, state));
    }

    /**
     * GET /api/ask — Single crop price query via query parameters (browser-testable).
     * Example: /api/ask?text=onion+price+Pune&lang=en&base=Pune&max_km=50&state=Gujarat
     */
    @GetMapping("/ask")
    public ResponseEntity<PriceService.AskOutcome> askGet(
            @RequestParam(required = false, defaultValue = "") String text,
            @RequestParam(required = false, defaultValue = "en") String lang,
            @RequestParam(required = false, defaultValue = "Pune") String base,
            @RequestParam(required = false, defaultValue = "50") Double maxKm,
            @RequestParam(required = false) String state) {
        return ResponseEntity.ok(priceService.ask(text, lang, base, maxKm, state));
    }

    /**
     * POST /api/ask-multi — Batch crop price query (2-5 crops in one request).
     * Body: same as /ask, but `text` can name multiple crops.
     * Also supports GET query params for browser testing:
     * GET /api/ask-multi?text=potato+tomato+cabbage+in+Pune&lang=en&base=Pune&max_km=50&state=Gujarat
     */
    @PostMapping("/ask-multi")
    public ResponseEntity<PriceService.BatchAskOutcome> askMulti(@Valid @RequestBody AskRequest request) {
        String text = request.text() == null ? "" : request.text();
        String lang = request.lang();
        if (lang == null || lang.isBlank()) {
            lang = "en";
        }
        String base = request.base();
        if (base == null || base.isBlank()) {
            base = "Pune";
        }
        Double maxKm = request.maxKm();
        if (maxKm == null) {
            maxKm = 50.0;
        }
        String state = request.state();
        return ResponseEntity.ok(priceService.askMulti(text, lang, base, maxKm, state));
    }

    /**
     * GET /api/ask-multi — Batch crop price query via query parameters (browser-testable).
     * Example: /api/ask-multi?text=potato+tomato+cabbage+in+Pune&lang=en&base=Pune&max_km=50&state=Gujarat
     */
    @GetMapping("/ask-multi")
    public ResponseEntity<PriceService.BatchAskOutcome> askMultiGet(
            @RequestParam(required = false, defaultValue = "") String text,
            @RequestParam(required = false, defaultValue = "en") String lang,
            @RequestParam(required = false, defaultValue = "Pune") String base,
            @RequestParam(required = false, defaultValue = "50") Double maxKm,
            @RequestParam(required = false) String state) {
        return ResponseEntity.ok(priceService.askMulti(text, lang, base, maxKm, state));
    }
}
