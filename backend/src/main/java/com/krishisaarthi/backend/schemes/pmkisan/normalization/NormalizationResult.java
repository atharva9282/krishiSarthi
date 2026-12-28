package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.util.List;

public record NormalizationResult(
        NormalizationStatus status,
        FactKey factKey,
        List<NormalizedFactObservation> normalizedObservations,
        List<String> reasonCodes,
        List<String> unresolvedQuestions,
        String mappingVersion,
        String releaseReference,
        List<String> sourceReferences,
        List<String> evidenceReferences,
        List<String> conflictReferences,
        boolean safeForFactResolution) {
    public NormalizationResult {
        requireNonNull(status, "status");
        requireNonNull(factKey, "factKey");
        normalizedObservations = List.copyOf(requireNonNull(normalizedObservations, "normalizedObservations"));
        reasonCodes = List.copyOf(requireNonNull(reasonCodes, "reasonCodes"));
        unresolvedQuestions = List.copyOf(requireNonNull(unresolvedQuestions, "unresolvedQuestions"));
        require(mappingVersion, "mappingVersion");
        require(releaseReference, "releaseReference");
        sourceReferences = List.copyOf(requireNonNull(sourceReferences, "sourceReferences"));
        evidenceReferences = List.copyOf(requireNonNull(evidenceReferences, "evidenceReferences"));
        conflictReferences = List.copyOf(requireNonNull(conflictReferences, "conflictReferences"));
    }

    private static <T> T requireNonNull(T value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value;
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}