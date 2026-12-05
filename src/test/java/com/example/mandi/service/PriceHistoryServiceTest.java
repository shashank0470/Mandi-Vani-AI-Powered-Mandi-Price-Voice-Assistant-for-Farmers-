package com.example.mandi.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for PriceHistoryService — trend computation.
 */
@SpringBootTest
class PriceHistoryServiceTest {

    @Autowired
    private PriceHistoryService history;

    @BeforeEach
    void setUp() {
        history.clear();
    }

    @Test
    void computeTrendNoHistory() {
        assertThat(history.computeTrend("Onion", "Pune")).isEqualTo("no_history");
    }

    @Test
    void computeTrendUp() {
        history.recordPricePoint("Onion", "Pune", 3000.0, "01/11/2026");
        history.recordPricePoint("Onion", "Pune", 3400.0, "02/11/2026");
        assertThat(history.computeTrend("Onion", "Pune")).isEqualTo("up");
    }

    @Test
    void computeTrendDown() {
        history.recordPricePoint("Tomato", "Pune", 1200.0, "01/11/2026");
        history.recordPricePoint("Tomato", "Pune", 1100.0, "02/11/2026");
        assertThat(history.computeTrend("Tomato", "Pune")).isEqualTo("down");
    }

    @Test
    void computeTrendStable() {
        history.recordPricePoint("Potato", "Pune", 1000.0, "01/11/2026");
        history.recordPricePoint("Potato", "Pune", 1010.0, "02/11/2026"); // 1% change
        assertThat(history.computeTrend("Potato", "Pune")).isEqualTo("stable");
    }

    @Test
    void getHistoryReturnsRecentPoints() {
        history.recordPricePoint("Onion", "Pune", 3000.0, "01/11/2026");
        history.recordPricePoint("Onion", "Pune", 3400.0, "02/11/2026");
        List<Map<String, Object>> points = history.getHistory("Onion", "Pune", 10);
        assertThat(points).hasSize(2);
    }
}
