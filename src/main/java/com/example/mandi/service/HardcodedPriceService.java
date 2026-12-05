package com.example.mandi.service;

import com.example.mandi.model.PriceRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hardcoded price data for testing when the live Agmarknet API is not available.
 *
 * Data covers realistic farmer questions in English and Hindi:
 *  - Single vegetable: "onion price Pune"
 *  - Multiple vegetables: "potato, tomato and cabbage in Nagpur"
 *  - Hindi: "पुणे मंडी में टमाटर का भाव क्या है?"
 *  - Code-mixed: "प्याज का भाव पुणे में kya hai"
 *
 * Prices are per quintal, dated 01/12/2026.
 */
@Component
public class HardcodedPriceService {

    @Value("${mandi.use-hardcoded-data:false}")
    private boolean enabled;

    /**
     * Returns hardcoded records for a crop if hardcoded mode is enabled.
     * Returns empty list if disabled or crop not in hardcoded set.
     */
    public List<PriceRecord> getHardcodedRecords(String crop) {
        if (!enabled) {
            return List.of();
        }

        return switch (crop == null ? "" : crop.trim()) {
            case "Onion" -> onionRecords();
            case "Tomato" -> tomatoRecords();
            case "Potato" -> potatoRecords();
            case "Cabbage" -> cabbageRecords();
            case "Brinjal" -> brinjalRecords();
            default -> List.of();
        };
    }

    public boolean isEnabled() {
        return enabled;
    }

    /* ========================================================================
       HARDCODED DATASETS (5 crops × multiple mandis)
       ======================================================================== */

    private List<PriceRecord> onionRecords() {
        List<PriceRecord> list = new ArrayList<>();
        list.add(new PriceRecord("Maharashtra", "Pune", "APMC Pune", "Onion", "Local", "Local",
                "01/12/2026", 3200.0, 4800.0, 4000.0));
        list.add(new PriceRecord("Maharashtra", "Nashik", "APMC Nashik", "Onion", "Local", "Local",
                "01/12/2026", 3000.0, 4500.0, 3700.0));
        list.add(new PriceRecord("Maharashtra", "Lasalgaon", "APMC Lasalgaon", "Onion", "Local", "Local",
                "01/12/2026", 2800.0, 4200.0, 3500.0));
        list.add(new PriceRecord("Maharashtra", "Kolhapur", "APMC Kolhapur", "Onion", "Local", "Local",
                "01/12/2026", 3100.0, 4600.0, 3800.0));
        list.add(new PriceRecord("Maharashtra", "Aurangabad", "APMC Aurangabad", "Onion", "Local", "Local",
                "01/12/2026", 2900.0, 4400.0, 3600.0));
        return list;
    }

    private List<PriceRecord> tomatoRecords() {
        List<PriceRecord> list = new ArrayList<>();
        list.add(new PriceRecord("Maharashtra", "Pune", "APMC Pune", "Tomato", "Local", "Local",
                "01/12/2026", 900.0, 1600.0, 1250.0));
        list.add(new PriceRecord("Maharashtra", "Nashik", "APMC Nashik", "Tomato", "Local", "Local",
                "01/12/2026", 1000.0, 1800.0, 1400.0));
        list.add(new PriceRecord("Maharashtra", "Nagpur", "APMC Nagpur", "Tomato", "Local", "Local",
                "01/12/2026", 1500.0, 2200.0, 1850.0));
        list.add(new PriceRecord("Maharashtra", "Kolhapur", "APMC Kolhapur", "Tomato", "Local", "Local",
                "01/12/2026", 700.0, 1300.0, 1000.0));
        list.add(new PriceRecord("Maharashtra", "Aurangabad", "APMC Aurangabad", "Tomato", "Local", "Local",
                "01/12/2026", 800.0, 1500.0, 1150.0));
        return list;
    }

    private List<PriceRecord> potatoRecords() {
        List<PriceRecord> list = new ArrayList<>();
        list.add(new PriceRecord("Maharashtra", "Pune", "APMC Pune", "Potato", "Local", "Local",
                "01/12/2026", 1000.0, 1600.0, 1300.0));
        list.add(new PriceRecord("Maharashtra", "Nagpur", "APMC Nagpur", "Potato", "Local", "Local",
                "01/12/2026", 900.0, 1400.0, 1150.0));
        list.add(new PriceRecord("Maharashtra", "Solapur", "APMC Solapur", "Potato", "Local", "Local",
                "01/12/2026", 800.0, 1300.0, 1050.0));
        list.add(new PriceRecord("Maharashtra", "Nashik", "APMC Nashik", "Potato", "Local", "Local",
                "01/12/2026", 1100.0, 1700.0, 1400.0));
        list.add(new PriceRecord("Maharashtra", "Kolhapur", "APMC Kolhapur", "Potato", "Local", "Local",
                "01/12/2026", 950.0, 1500.0, 1200.0));
        return list;
    }

    private List<PriceRecord> cabbageRecords() {
        List<PriceRecord> list = new ArrayList<>();
        list.add(new PriceRecord("Maharashtra", "Kolhapur", "APMC Kolhapur", "Cabbage", "Local", "Local",
                "01/12/2026", 500.0, 900.0, 700.0));
        list.add(new PriceRecord("Maharashtra", "Pune", "APMC Pune", "Cabbage", "Local", "Local",
                "01/12/2026", 600.0, 1000.0, 800.0));
        list.add(new PriceRecord("Maharashtra", "Nashik", "APMC Nashik", "Cabbage", "Local", "Local",
                "01/12/2026", 550.0, 950.0, 750.0));
        list.add(new PriceRecord("Maharashtra", "Nagpur", "APMC Nagpur", "Cabbage", "Local", "Local",
                "01/12/2026", 400.0, 800.0, 600.0));
        list.add(new PriceRecord("Maharashtra", "Aurangabad", "APMC Aurangabad", "Cabbage", "Local", "Local",
                "01/12/2026", 450.0, 850.0, 650.0));
        return list;
    }

    private List<PriceRecord> brinjalRecords() {
        List<PriceRecord> list = new ArrayList<>();
        list.add(new PriceRecord("Maharashtra", "Aurangabad", "APMC Aurangabad", "Brinjal", "Local", "Local",
                "01/12/2026", 1800.0, 2800.0, 2300.0));
        list.add(new PriceRecord("Maharashtra", "Pune", "APMC Pune", "Brinjal", "Local", "Local",
                "01/12/2026", 1600.0, 2600.0, 2100.0));
        list.add(new PriceRecord("Maharashtra", "Nashik", "APMC Nashik", "Brinjal", "Local", "Local",
                "01/12/2026", 1700.0, 2700.0, 2200.0));
        list.add(new PriceRecord("Maharashtra", "Kolhapur", "APMC Kolhapur", "Brinjal", "Local", "Local",
                "01/12/2026", 1500.0, 2500.0, 2000.0));
        list.add(new PriceRecord("Maharashtra", "Nagpur", "APMC Nagpur", "Brinjal", "Local", "Local",
                "01/12/2026", 1900.0, 2900.0, 2400.0));
        return list;
    }

    /* ========================================================================
       EXAMPLE FARMER QUESTIONS (for UI quick-chips)
       ======================================================================== */

    /**
     * Returns example farmer questions grouped by language.
     * These match exactly what farmers would ask.
     */
    public Map<String, List<String>> getExampleQuestions() {
        Map<String, List<String>> questions = new HashMap<>();

        questions.put("en", List.of(
                "onion price Pune",
                "tomato rate Nashik",
                "potato cabbage onion Nagpur",
                "tomato potato brinjal Kolhapur",
                "should I sell onion today?",
                "pyaaz ka bhav Pune mein kya hai",
                "tamatar ka bhav Nashik mein kya hai",
                "aloo pyaz tamatar ka bhav Nagpur mein"
        ));

        questions.put("hi", List.of(
                "पुणे मंडी में टमाटर का भाव क्या है?",
                "नाशिक मंडी में प्याज का भाव क्या है?",
                "नागपुर मंडी में आलू प्याज टमाटर का भाव क्या है?",
                "कोल्हापुर मंडी में बैंगन का भाव क्या है?",
                "औरंगाबाद मंडी में आलू प्याज टमाटर बैंगन गोभी का भाव क्या है?",
                "क्या मैं आज प्याज बेचूं?",
                "प्याज का क्या भाव है?",
                "टमाटर का क्या भाव है?"
        ));

        questions.put("mr", List.of(
                "पुणे मंडीत टोमॅटोचे भाव काय आहे?",
                "नाशिक मंडीत कांद्याचे भाव काय आहे?",
                "नागपूर मंडीत बटाटा कांदा टोमॅटोचे भाव काय आहे?",
                "कोल्हापूर मंडीत वांगीचे भाव काय आहे?",
                "औरंगाबाद मंडीत बटाटा कांदा टोमॅटो वांगी कोबींचे भाव काय आहे?",
                "मी आज कांदा विकावे का?",
                "कांद्याचे भाव काय आहे?",
                "टोमॅटोचे भाव काय आहे?"
        ));

        return questions;
    }
}
