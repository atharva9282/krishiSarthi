package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

public record NormalizationContext(
        LocalDate assessmentDate,
        Instant observationCutoff,
        String jurisdiction,
        String scope,
        String normalizerVersion,
        Optional<String> pinnedMappingVersion,
        Optional<String> pinnedReleaseReference,
        Optional<String> assessmentReference) {
    public NormalizationContext {
        if (assessmentDate == null) {
            throw new IllegalArgumentException("assessmentDate is required");
        }
        if (observationCutoff == null) {
            throw new IllegalArgumentException("observationCutoff is required");
        }
        require(jurisdiction, "jurisdiction");
        require(scope, "scope");
        require(normalizerVersion, "normalizerVersion");
        if (pinnedMappingVersion == null) {
            throw new IllegalArgumentException("pinnedMappingVersion is required");
        }
        pinnedMappingVersion.ifPresent(v -> require(v, "pinnedMappingVersion"));
        if (pinnedReleaseReference == null) {
            throw new IllegalArgumentException("pinnedReleaseReference is required");
        }
        pinnedReleaseReference.ifPresent(v -> require(v, "pinnedReleaseReference"));
        if (assessmentReference == null) {
            throw new IllegalArgumentException("assessmentReference is required");
        }
        assessmentReference.ifPresent(v -> require(v, "assessmentReference"));
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}