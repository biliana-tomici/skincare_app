package com.skincareai.skin;

import java.util.Locale;
import java.util.Optional;

public enum SkinType {
    NORMAL,
    DRY,
    OILY,
    COMBINATION,
    SENSITIVE;

    public static Optional<SkinType> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(valueOf(value.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
