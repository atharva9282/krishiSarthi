package com.krishisaarthi.backend.schemes.pmkisan.rules;

import java.util.Objects;

public record SourceDocument(String key, String description, String limitation) {
    public SourceDocument {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(limitation, "limitation");
        if (!key.matches("[A-E]-S\\d+") || description.isBlank() || limitation.isBlank()) {
            throw new IllegalArgumentException("Invalid source document");
        }
    }
}
