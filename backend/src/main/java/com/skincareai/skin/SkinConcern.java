package com.skincareai.skin;

import java.util.Locale;
import java.util.Optional;

public enum SkinConcern {
    ACNE,
    REDNESS,
    HYPERPIGMENTATION,
    WRINKLES;

    public static Optional<SkinConcern> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        if (normalized.equals("SPOTS") || normalized.equals("DARK_SPOTS")) {
            return Optional.of(HYPERPIGMENTATION);
        }
        try {
            return Optional.of(valueOf(normalized));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
