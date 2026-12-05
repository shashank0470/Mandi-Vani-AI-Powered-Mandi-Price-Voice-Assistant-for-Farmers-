package com.example.mandi.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Request body for price query endpoints.
 * Fields match the original Python endpoint: text, lang, base, max_km.
 */
public record AskRequest(
        @JsonProperty("text")
        @Size(max = 500, message = "Question must be at most 500 characters")
        String text,

        @JsonProperty("lang")
        @Size(max = 10, message = "Language code must be at most 10 characters")
        String lang,

        @JsonProperty("base")
        @Size(max = 100, message = "Town name must be at most 100 characters")
        String base,

        @JsonProperty("max_km")
        @Min(value = 1, message = "Max distance must be at least 1 km")
        @Max(value = 1000, message = "Max distance must be at most 1000 km")
        Double maxKm,

        @JsonProperty("state")
        @Size(max = 100, message = "State name must be at most 100 characters")
        String state
) {
}
