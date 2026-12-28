package com.krishisaarthi.backend.schemes.pmkisan.rules;

import java.util.Objects;

public record RuleId(String value) {
    public RuleId {
        Objects.requireNonNull(value, "value");
        if (!value.matches("PMK-MASTER-(?!000)\\d{3}")) {
            throw new IllegalArgumentException("Invalid master rule identifier: " + value);
        }
    }
}
