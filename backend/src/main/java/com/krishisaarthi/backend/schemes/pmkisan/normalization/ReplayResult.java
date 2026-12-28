package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import java.util.List;
import java.util.Optional;

/** Result of a historical replay attempt. */
public record ReplayResult(
        String assessmentReference,
        String originalMappingVersion,
        String replayedMappingVersion,
        ReplayStatus status,
        List<String> reasons,
        List<NormalizationResult> results) {
    public ReplayResult {
        if (assessmentReference == null) {
            throw new IllegalArgumentException("assessmentReference is required");
        }
        if (originalMappingVersion == null) {
            throw new IllegalArgumentException("originalMappingVersion is required");
        }
        if (replayedMappingVersion == null) {
            throw new IllegalArgumentException("replayedMappingVersion is required");
        }
        if (status == null) {
            throw new IllegalArgumentException("status is required");
        }
        reasons = List.copyOf(requiredNonNull(reasons, "reasons"));
        results = List.copyOf(requiredNonNull(results, "results"));
    }

    private static <T> List<T> requiredNonNull(List<T> value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value;
    }
}