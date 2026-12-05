package com.example.mandi.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A single mandi price record from Agmarknet (data.gov.in) or the saved snapshot.
 * Snake-case JSON fields are mapped with {@link JsonProperty}.
 */
public record PriceRecord(
        @JsonProperty("state") String state,
        @JsonProperty("district") String district,
        @JsonProperty("market") String market,
        @JsonProperty("commodity") String commodity,
        @JsonProperty("variety") String variety,
        @JsonProperty("grade") String grade,
        @JsonProperty("arrival_date") String arrivalDate,
        @JsonProperty("min_price") Double minPrice,
        @JsonProperty("max_price") Double maxPrice,
        @JsonProperty("modal_price") Double modalPrice
) {
}
