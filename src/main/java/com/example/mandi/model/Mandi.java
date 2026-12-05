package com.example.mandi.model;

import java.util.List;

/**
 * A mandi (market) entry loaded from {@code mandis.json}.
 */
public record Mandi(
        String name,
        double lat,
        double lon,
        String district,
        List<String> aliases
) {
}
