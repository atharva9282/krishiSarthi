package com.krishisaarthi.backend.knowledge.model;

import java.util.Arrays;

/**
 * Supported languages for KrishiSaarthi agricultural knowledge documents and farmer queries.
 */
public enum Language {
    ENGLISH("en", "English"),
    HINDI("hi", "Hindi"),
    MARATHI("mr", "Marathi");

    private final String code;
    private final String displayName;

    Language(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    /**
     * Parses an ISO language code ("en", "hi", "mr") or display name ("English", "Hindi", "Marathi").
     *
     * @param value input language identifier
     * @return matched {@link Language}
     */
    public static Language fromCodeOrName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Language must not be null or blank");
        }
        String normalized = value.strip();
        return Arrays.stream(values())
                .filter(lang -> lang.code.equalsIgnoreCase(normalized)
                        || lang.displayName.equalsIgnoreCase(normalized)
                        || lang.name().equalsIgnoreCase(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unsupported language '" + normalized + "'. Supported languages: en, hi, mr"
                ));
    }
}
