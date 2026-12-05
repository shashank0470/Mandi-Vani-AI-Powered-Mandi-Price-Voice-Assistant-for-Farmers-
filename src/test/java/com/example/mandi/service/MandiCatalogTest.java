package com.example.mandi.service;

import com.example.mandi.model.Mandi;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for MandiCatalog — market resolution and data loading.
 */
@SpringBootTest
class MandiCatalogTest {

    @Autowired
    private MandiCatalog catalog;

    @Test
    void catalogHasMultipleMandis() {
        assertThat(catalog.mandis().size()).isGreaterThanOrEqualTo(14);
    }

    @Test
    void resolveMarketExactName() {
        Mandi m = catalog.resolveMarket("Pune");
        assertThat(m).isNotNull();
        assertThat(m.name()).isEqualTo("Pune");
    }

    @Test
    void resolveMarketCaseInsensitive() {
        Mandi m = catalog.resolveMarket("pune");
        assertThat(m).isNotNull();
        assertThat(m.name()).isEqualTo("Pune");
    }

    @Test
    void resolveMarketWithTrailingSpaces() {
        Mandi m = catalog.resolveMarket("APMC Pune ");
        assertThat(m).isNotNull();
        assertThat(m.name()).isEqualTo("Pune");
    }

    @Test
    void resolveMarketDistrictFallback() {
        // "APMC Kolhapur" contains district Kolhapur
        Mandi m = catalog.resolveMarket("APMC Kolhapur");
        assertThat(m).isNotNull();
        assertThat(m.name()).isEqualTo("Kolhapur");
    }

    @Test
    void resolveMarketUnknownReturnsNull() {
        Mandi m = catalog.resolveMarket("Unknown Market XYZ");
        assertThat(m).isNull();
    }

    @Test
    void savedRecordsOnionNotEmpty() {
        var records = catalog.savedRecords("Onion");
        assertThat(records).isNotEmpty();
    }

    @Test
    void savedRecordsExcludesSweetPotatoFromPotato() {
        var potatoRecords = catalog.savedRecords("Potato");
        assertThat(potatoRecords)
                .noneMatch(r -> "Sweet Potato".equalsIgnoreCase(r.commodity()));
    }

    @Test
    void cropsWithData() {
        var crops = catalog.cropsWithData();
        assertThat(crops).contains("Onion", "Tomato", "Potato", "Cabbage", "Brinjal");
    }
}
