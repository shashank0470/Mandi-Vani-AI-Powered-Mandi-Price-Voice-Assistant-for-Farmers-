package com.example.mandi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.*;

/**
 * Loads state -> district -> market and state -> commodity data from
 * {@code mandi-data.json} and serves it to the frontend for cascading dropdowns.
 *
 * Also provides translation maps so state and commodity names can be displayed
 * in English, Hindi or Marathi based on the selected UI language.
 */
@Component
public class StateTownCommodityService {

    // state -> districts -> markets
    private final Map<String, Map<String, List<String>>> stateDistrictMarkets = new LinkedHashMap<>();
    // state -> flat list of all markets
    private final Map<String, List<String>> stateMarkets = new LinkedHashMap<>();
    // state -> commodities
    private final Map<String, List<String>> stateCommodities = new LinkedHashMap<>();

    // Translation maps: English -> Hindi / Marathi
    private final Map<String, String> stateHi = new LinkedHashMap<>();
    private final Map<String, String> stateMr = new LinkedHashMap<>();
    private final Map<String, String> commodityHi = new LinkedHashMap<>();
    private final Map<String, String> commodityMr = new LinkedHashMap<>();

    @PostConstruct
    public void init() throws Exception {
        ObjectMapper om = new ObjectMapper();
        try (InputStream is = new ClassPathResource("mandi-data.json").getInputStream()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> root = om.readValue(is, Map.class);
            for (Map.Entry<String, Object> stateEntry : root.entrySet()) {
                String state = stateEntry.getKey();
                @SuppressWarnings("unchecked")
                Map<String, Object> stateData = (Map<String, Object>) stateEntry.getValue();

                @SuppressWarnings("unchecked")
                Map<String, List<String>> districts =
                        (Map<String, List<String>>) stateData.get("districts");
                stateDistrictMarkets.put(state, districts);

                // Flatten markets for this state
                List<String> allMarkets = new ArrayList<>();
                for (List<String> markets : districts.values()) {
                    allMarkets.addAll(markets);
                }
                stateMarkets.put(state, allMarkets);

                @SuppressWarnings("unchecked")
                List<String> commodities = (List<String>) stateData.get("commodities");
                stateCommodities.put(state, commodities);
            }
        }
        initTranslations();
    }

    private void initTranslations() {
        // ---- State translations ----
        stateHi.put("Andaman and Nicobar", "अंडमान और निकोबार");
        stateHi.put("Andhra Pradesh", "आंध्र प्रदेश");
        stateHi.put("Assam", "असम");
        stateHi.put("Bihar", "बिहार");
        stateHi.put("Chandigarh", "चंडीगढ़");
        stateHi.put("Chattisgarh", "छत्तीसगढ़");
        stateHi.put("Goa", "गोवा");
        stateHi.put("Gujarat", "गुजरात");
        stateHi.put("Haryana", "हरियाणा");
        stateHi.put("Himachal Pradesh", "हिमाचल प्रदेश");
        stateHi.put("Jammu and Kashmir", "जम्मू और कश्मीर");
        stateHi.put("Karnataka", "कर्नाटक");
        stateHi.put("Keralam", "केरल");
        stateHi.put("Madhya Pradesh", "मध्य प्रदेश");
        stateHi.put("Maharashtra", "महाराष्ट्र");
        stateHi.put("NCT of Delhi", "दिल्ली");
        stateHi.put("Nagaland", "नागालैंड");
        stateHi.put("Odisha", "ओडिशा");
        stateHi.put("Punjab", "पंजाब");
        stateHi.put("Rajasthan", "राजस्थान");
        stateHi.put("Tamil Nadu", "तमिलनाडु");
        stateHi.put("Telangana", "तेलंगाना");
        stateHi.put("Tripura", "त्रिपुरा");
        stateHi.put("Uttar Pradesh", "उत्तर प्रदेश");
        stateHi.put("Uttarakhand", "उत्तराखंड");
        stateHi.put("West Bengal", "पश्चिम बंगाल");

        stateMr.put("Andaman and Nicobar", "अंडमान आणि निकोबार");
        stateMr.put("Andhra Pradesh", "आंध्र प्रदेश");
        stateMr.put("Assam", "असम");
        stateMr.put("Bihar", "बिहार");
        stateMr.put("Chandigarh", "चंडीगढ़");
        stateMr.put("Chattisgarh", "छत्तीसगढ़");
        stateMr.put("Goa", "गोवा");
        stateMr.put("Gujarat", "गुजरात");
        stateMr.put("Haryana", "हरियाणा");
        stateMr.put("Himachal Pradesh", "हिमाचल प्रदेश");
        stateMr.put("Jammu and Kashmir", "जम्मू व कश्मीर");
        stateMr.put("Karnataka", "कर्नाटक");
        stateMr.put("Keralam", "केरळ");
        stateMr.put("Madhya Pradesh", "मध्य प्रदेश");
        stateMr.put("Maharashtra", "महाराष्ट्र");
        stateMr.put("NCT of Delhi", "दिल्ली");
        stateMr.put("Nagaland", "नागालँड");
        stateMr.put("Odisha", "ओडिशा");
        stateMr.put("Punjab", "पंजाब");
        stateMr.put("Rajasthan", "राजस्थान");
        stateMr.put("Tamil Nadu", "तमिळनाडु");
        stateMr.put("Telangana", "तेलंगाणा");
        stateMr.put("Tripura", "त्रिपुरा");
        stateMr.put("Uttar Pradesh", "उत्तर प्रदेश");
        stateMr.put("Uttarakhand", "उत्तराखंड");
        stateMr.put("West Bengal", "पश्चिम बंगाल");

        // ---- Commodity translations (common ones) ----
        commodityHi.put("Onion", "प्याज");
        commodityHi.put("Tomato", "टमाटर");
        commodityHi.put("Potato", "आलू");
        commodityHi.put("Brinjal", "बैंगन");
        commodityHi.put("Cabbage", "पत्ता गोभी");
        commodityHi.put("Garlic", "लहसुन");
        commodityHi.put("Ginger(Green)", "हरी अदरक");
        commodityHi.put("Green Chilli", "हरी मिर्च");
        commodityHi.put("Coriander(Leaves)", "हरा धनिया");
        commodityHi.put("Cucumber", "खीरा");
        commodityHi.put("Cucumbar(Kheera)", "खीरा");
        commodityHi.put("Lemon", "निम्बू");
        commodityHi.put("Papaya", "पपीता");
        commodityHi.put("Pumpkin", "कद्दू");
        commodityHi.put("Raddish", "मूली");
        commodityHi.put("Spinach", "पालक");
        commodityHi.put("Sweet Potato", "शकरकंद");
        commodityHi.put("Turmeric", "हल्दी");
        commodityHi.put("Cauliflower", "फूलगोभी");
        commodityHi.put("Carrot", "गाजर");
        commodityHi.put("Lady Finger", "भिंडी");
        commodityHi.put("Bhindi(Ladies Finger)", "भिंडी");
        commodityHi.put("Bottle gourd", "लौकी");
        commodityHi.put("Bitter gourd", "करेला");
        commodityHi.put("Ridgeguard(Tori)", "तोरई");
        commodityHi.put("Snakeguard", "चिचिंडा");
        commodityHi.put("Green Gram(Moong)(Whole)", "हरी मूंग");
        commodityHi.put("Black Gram(Urd Beans)(Whole)", "उड़द");
        commodityHi.put("Red gram/Arhar/Tur(whole)", "अरहर/तूर");
        commodityHi.put("Green Peas", "हरे मटर");
        commodityHi.put("Peas Wet", "हरे मटर");
        commodityHi.put("Groundnut", "मूंगफली");
        commodityHi.put("Mustard", "सरसों");
        commodityHi.put("Sesamum(Sesame,Gingelly,Til)", "तिल");
        commodityHi.put("Coconut", "नारियल");
        commodityHi.put("Banana", "केला");
        commodityHi.put("Mango", "आम");
        commodityHi.put("Orange", "संतरा");
        commodityHi.put("Apple", "सेब");
        commodityHi.put("Grapes", "अंगूर");
        commodityHi.put("Pomegranate", "अनार");
        commodityHi.put("Papaya(Raw)", "कच्चा पपीता");
        commodityHi.put("Lemon", "नींबू");
        commodityHi.put("Guava", "अमरूद");
        commodityHi.put("Watermelon", "तरबूज");
        commodityHi.put("Water Melon", "तरबूज");
        commodityHi.put("Muskmelon", "खरबूजा");
        commodityHi.put("Karbuja(Musk Melon)", "खरबूजा");
        commodityHi.put("Custard Apple(Sharifa)", "शरीफा");
        commodityHi.put("Chikoos(Sapota)", "चीकू");
        commodityHi.put("Pineapple", "अनानास");
        commodityHi.put("Tender Coconut", "नारियल पानी");
        commodityHi.put("Tapioca", "साबुदाना");
        commodityHi.put("Elephant Yam(Suran)/Amorphophallus", "सूरण");
        commodityHi.put("Colacasia", "अरबी");
        commodityHi.put("Taro (Arvi) Stem", "अरबी का तना");
        commodityHi.put("Drumstick", "सहजन");
        commodityHi.put("Beans", "बीन्स");
        commodityHi.put("Cluster beans", "ग्वार फली");
        commodityHi.put("French Beans(Frasbean)", "फ्रेंच बीन्स");
        commodityHi.put("Cowpea(Veg)", "लोबिया");
        commodityHi.put("Green Gram Dal(Moong Dal)", "मूंग दाल");
        commodityHi.put("Black Gram Dal(Urd Dal)", "उड़द दाल");
        commodityHi.put("Red gram split/Arhar dal/Tur dal", "तूर दाल");
        commodityHi.put("Lentil(Masur)(Whole)", "मसूर");
        commodityHi.put("Rice", "चावल");
        commodityHi.put("Rice(Fine/Superfine/Grade A)", "बासमती चावल");
        commodityHi.put("Paddy(Common)", "धान");
        commodityHi.put("Paddy(Basmati)", "बासमती धान");
        commodityHi.put("Wheat", "गेहूं");
        commodityHi.put("Wheat Atta", "गेहूं का आटा");
        commodityHi.put("Maize", "मक्का");
        commodityHi.put("Jowar(Sorghum)", "ज्वार");
        commodityHi.put("Bajra(Pearl Millet/Cumbu)", "बाजरा");
        commodityHi.put("Ragi(Finger Millet)", "रागी");
        commodityHi.put("Soyabean", "सोयाबीन");
        commodityHi.put("Ground Nut Seed", "मूंगफली बीज");
        commodityHi.put("Sunflower/Sunflower Seed", "सूरजमुखी");
        commodityHi.put("Castor Seed", "अरंडी");
        commodityHi.put("Sesamum(Sesame,Gingelly,Til)", "तिल");
        commodityHi.put("Cotton", "कपास");
        commodityHi.put("Cotton Seed", "कपास बीज");
        commodityHi.put("Sugarcane", "गन्ना");
        commodityHi.put("Gur(Jaggery)", "गुड़");
        commodityHi.put("Sugar", "चीनी");
        commodityHi.put("Tamarind Fruit", "इमली");
        commodityHi.put("Tamarind", "इमली");

        commodityMr.put("Onion", "कांदा");
        commodityMr.put("Tomato", "टोमॅटो");
        commodityMr.put("Potato", "बटाटा");
        commodityMr.put("Brinjal", "वांगी");
        commodityMr.put("Cabbage", "कोबी");
        commodityMr.put("Garlic", "लसूण");
        commodityMr.put("Ginger(Green)", "हरी आले");
        commodityMr.put("Green Chilli", "हरी मिरची");
        commodityMr.put("Coriander(Leaves)", "हरी कोथिंबीर");
        commodityMr.put("Cucumber", "सोसे");
        commodityMr.put("Cucumbar(Kheera)", "सोसे");
        commodityMr.put("Lemon", "लिंबू");
        commodityMr.put("Papaya", "पपई");
        commodityMr.put("Pumpkin", "भोपळा");
        commodityMr.put("Raddish", "मूळा");
        commodityMr.put("Spinach", "पालक भाजी");
        commodityMr.put("Sweet Potato", "रताळे");
        commodityMr.put("Turmeric", "हळद");
        commodityMr.put("Cauliflower", "फुलकोबी");
        commodityMr.put("Carrot", "गाजर");
        commodityMr.put("Lady Finger", "भेंडी");
        commodityMr.put("Bhindi(Ladies Finger)", "भेंडी");
        commodityMr.put("Bottle gourd", "दूधी");
        commodityMr.put("Bitter gourd", "कारली");
        commodityMr.put("Ridgeguard(Tori)", "दोडका");
        commodityMr.put("Snakeguard", "चिचिण्डा");
        commodityMr.put("Green Gram(Moong)(Whole)", "हरी मूग");
        commodityMr.put("Black Gram(Urd Beans)(Whole)", "उडीद");
        commodityMr.put("Red gram/Arhar/Tur(whole)", "तूर");
        commodityMr.put("Green Peas", "हिरवे वाटाणे");
        commodityMr.put("Peas Wet", "हिरवे वाटाणे");
        commodityMr.put("Groundnut", "शेंगा");
        commodityMr.put("Mustard", "मोहरी");
        commodityMr.put("Sesamum(Sesame,Gingelly,Til)", "तिळ");
        commodityMr.put("Coconut", "नारळ");
        commodityMr.put("Banana", "केळे");
        commodityMr.put("Mango", "आंबा");
        commodityMr.put("Orange", "संतरा");
        commodityMr.put("Apple", "सफरचंद");
        commodityMr.put("Grapes", "द्राक्षे");
        commodityMr.put("Pomegranate", "डाळिंब");
        commodityMr.put("Papaya(Raw)", "कच्ची पपई");
        commodityMr.put("Guava", "पेरे");
        commodityMr.put("Watermelon", "कालिंगड");
        commodityMr.put("Water Melon", "कालिंगड");
        commodityMr.put("Muskmelon", "खरबूज");
        commodityMr.put("Karbuja(Musk Melon)", "खरबूज");
        commodityMr.put("Custard Apple(Sharifa)", "शरIFA");
        commodityMr.put("Chikoos(Sapota)", "चीकू");
        commodityMr.put("Pineapple", "अननस");
        commodityMr.put("Tender Coconut", "पाणी नारळ");
        commodityMr.put("Tapioca", "साबुदाणा");
        commodityMr.put("Elephant Yam(Suran)/Amorphophallus", "सूरण");
        commodityMr.put("Colacasia", "अळू");
        commodityMr.put("Drumstick", "शेगवा");
        commodityMr.put("Beans", "बीन्स");
        commodityMr.put("Cluster beans", "गवार फळे");
        commodityMr.put("French Beans(Frasbean)", "फ्रेंच बीन्स");
        commodityMr.put("Cowpea(Veg)", "चवळी");
        commodityMr.put("Green Gram Dal(Moong Dal)", "मूग डाळ");
        commodityMr.put("Black Gram Dal(Urd Dal)", "उडीद डाळ");
        commodityMr.put("Red gram split/Arhar dal/Tur dal", "तूर डाळ");
        commodityMr.put("Lentil(Masur)(Whole)", "मसूर");
        commodityMr.put("Rice", "तांदूळ");
        commodityMr.put("Rice(Fine/Superfine/Grade A)", "बासमती तांदूळ");
        commodityMr.put("Paddy(Common)", "धान");
        commodityMr.put("Paddy(Basmati)", "बासमती धान");
        commodityMr.put("Wheat", "गहू");
        commodityMr.put("Wheat Atta", "गहू पिठ");
        commodityMr.put("Maize", "मका");
        commodityMr.put("Jowar(Sorghum)", "ज्वारी");
        commodityMr.put("Bajra(Pearl Millet/Cumbu)", "बाजरी");
        commodityMr.put("Ragi(Finger Millet)", "नाचणी");
        commodityMr.put("Soyabean", "सोयाबीन");
        commodityMr.put("Ground Nut Seed", "शेंगा बी");
        commodityMr.put("Sunflower/Sunflower Seed", "सूर्यफुल");
        commodityMr.put("Castor Seed", "एरण्डी");
        commodityMr.put("Cotton", "कापूस");
        commodityMr.put("Sugarcane", "ऊस");
        commodityMr.put("Gur(Jaggery)", "गूळ");
        commodityMr.put("Sugar", "साखर");
        commodityMr.put("Tamarind Fruit", "चिंच");
        commodityMr.put("Tamarind", "चिंच");
    }

    /* ========================================================================
       Public API
       ======================================================================== */

    public List<String> getStates() {
        return new ArrayList<>(stateDistrictMarkets.keySet());
    }

    public List<String> getMarketsForState(String state) {
        return stateMarkets.getOrDefault(state, List.of());
    }

    public List<String> getCommoditiesForState(String state) {
        return stateCommodities.getOrDefault(state, List.of());
    }

    public List<String> getDistrictsForState(String state) {
        Map<String, List<String>> districts = stateDistrictMarkets.get(state);
        return districts != null ? new ArrayList<>(districts.keySet()) : List.of();
    }

    public List<String> getMarketsForDistrict(String state, String district) {
        Map<String, List<String>> districts = stateDistrictMarkets.get(state);
        if (districts == null) return List.of();
        return districts.getOrDefault(district, List.of());
    }

    /**
     * Translate a state name to the given language.
     */
    public String translateState(String state, String lang) {
        if ("hi".equals(lang)) return stateHi.getOrDefault(state, state);
        if ("mr".equals(lang)) return stateMr.getOrDefault(state, state);
        return state;
    }

    /**
     * Translate a commodity name to the given language.
     */
    public String translateCommodity(String commodity, String lang) {
        if ("hi".equals(lang)) return commodityHi.getOrDefault(commodity, commodity);
        if ("mr".equals(lang)) return commodityMr.getOrDefault(commodity, commodity);
        return commodity;
    }

    /**
     * Translate a list of commodities to the given language.
     */
    public List<String> translateCommodities(List<String> commodities, String lang) {
        List<String> result = new ArrayList<>();
        for (String c : commodities) {
            result.add(translateCommodity(c, lang));
        }
        return result;
    }
}
