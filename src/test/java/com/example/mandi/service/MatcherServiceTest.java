package com.example.mandi.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for MatcherService — crop and mandi name matching.
 */
@SpringBootTest
class MatcherServiceTest {

    @Autowired
    private MatcherService matcher;

    @Test
    void findCommodityExactMatch() {
        assertThat(matcher.findCommodity("pyaaz ka bhav Pune mein kya hai")).isEqualTo("Onion");
        assertThat(matcher.findCommodity("tamatar rate kya hai")).isEqualTo("Tomato");
        assertThat(matcher.findCommodity("aloo price Nashik")).isEqualTo("Potato");
        assertThat(matcher.findCommodity("kobi bhav")).isEqualTo("Cabbage");
    }

    @Test
    void findCommodityMarathi() {
        assertThat(matcher.findCommodity("कांदा भाव")).isEqualTo("Onion");
        assertThat(matcher.findCommodity("बटाटा भाव")).isEqualTo("Potato");
        assertThat(matcher.findCommodity("टोमॅटो भाव")).isEqualTo("Tomato");
    }

    @Test
    void findCommodityHindi() {
        assertThat(matcher.findCommodity("प्याज का भाव क्या है")).isEqualTo("Onion");
        assertThat(matcher.findCommodity("टमाटर का भाव")).isEqualTo("Tomato");
    }

    @Test
    void findCommodityNoMatch() {
        assertThat(matcher.findCommodity("hello world")).isNull();
        assertThat(matcher.findCommodity("")).isNull();
        assertThat(matcher.findCommodity(null)).isNull();
    }

    @Test
    void findCommodityHindiDevanagari() {
        assertThat(matcher.findCommodity("टमाटर")).isEqualTo("Tomato");
        assertThat(matcher.findCommodity("प्याज")).isEqualTo("Onion");
        assertThat(matcher.findCommodity("आलू")).isEqualTo("Potato");
        assertThat(matcher.findCommodity("बैंगन")).isEqualTo("Brinjal");
        assertThat(matcher.findCommodity("पत्ता गोभी")).isEqualTo("Cabbage");
    }

    @Test
    void findCommodityHindiFullSentence() {
        assertThat(matcher.findCommodity("पुणे मंडी में टमाटर का भाव क्या है?")).isEqualTo("Tomato");
        assertThat(matcher.findCommodity("प्याज का क्या भाव है?")).isEqualTo("Onion");
        assertThat(matcher.findCommodity("आलू का भाव क्या है?")).isEqualTo("Potato");
    }

    @Test
    void findAllCommoditiesHindiMulti() {
        List<String> crops = matcher.findAllCommodities("आलू प्याज टमाटर का भाव क्या है?");
        assertThat(crops).containsExactly("Potato", "Onion", "Tomato");
    }

    @Test
    void findAllCommoditiesMarathiMulti() {
        List<String> crops = matcher.findAllCommodities("बटाटा कांदा टोमॅटोचे भाव काय आहे?");
        assertThat(crops).containsExactly("Potato", "Onion", "Tomato");
    }

    @Test
    void findAllCommoditiesMultiCrop() {
        List<String> crops = matcher.findAllCommodities("potato, tomato and cabbage in Pune");
        assertThat(crops).containsExactly("Potato", "Tomato", "Cabbage");
    }

    @Test
    void findAllCommoditiesOrderByMention() {
        List<String> crops = matcher.findAllCommodities("onion and potato price");
        assertThat(crops).containsExactly("Onion", "Potato");
    }

    @Test
    void findAllCommoditiesEmpty() {
        assertThat(matcher.findAllCommodities("hello")).isEmpty();
        assertThat(matcher.findAllCommodities("")).isEmpty();
    }

    @Test
    void findMandiExact() {
        assertThat(matcher.findMandi("Pune")).isEqualTo("Pune");
        assertThat(matcher.findMandi("नाशिक")).isEqualTo("Nashik");
    }

    @Test
    void findMandiNotInCatalog() {
        // Nagpur is now in the expanded catalog
        assertThat(matcher.findMandi("Nagpur")).isEqualTo("Nagpur");
        // A random town not in catalog
        assertThat(matcher.findMandi("New York")).isNull();
    }

    @Test
    void kmBetweenPositive() {
        double km = matcher.kmBetween(
                new com.example.mandi.model.Mandi("Pune", 18.5204, 73.8567, "Pune", List.of()),
                new com.example.mandi.model.Mandi("Mumbai", 19.0760, 72.8777, "Mumbai", List.of())
        );
        assertThat(km).isPositive();
        assertThat(km).isBetween(100.0, 200.0); // Pune to Mumbai is ~150 km
    }
}
