package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

public record NormalizationContext(
        LocalDate assessmentDate,
        Instant observationCutoff,
        String jurisdiction,
        String scope,
        String normalizerVersion,
        Optional<String> pinnedMappingVersion) {
    public NormalizationContext {
        Objects.requireNonNull(assessmentDate, "assessmentDate");
        Objects.requireNonNull(observationCutoff, "observationCutoff");
        require(jurisdiction, "jurisdiction");
        require(scope, "scope");
        require(normalizerVersion, "normalizerVersion");
        Objects.requireNonNull(pinnedMappingVersion, "pinnedMappingVersion");
        pinnedMappingVersion.ifPresent(v -> require(v, "pinnedMappingVersion"));
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}