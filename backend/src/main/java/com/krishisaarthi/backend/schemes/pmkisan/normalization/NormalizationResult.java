package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.util.List;
import java.util.Objects;

public record NormalizationResult(
        NormalizationStatus status,
        FactKey factKey,
        List<NormalizedFactObservation> normalizedObservations,
        List<String> reasonCodes,
        List<String> unresolvedQuestions,
        String mappingVersion,
        List<String> sourceReferences,
        List<String> evidenceReferences,
        List<String> conflictReferences,
        boolean safeForFactResolution) {
    public NormalizationResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(factKey, "factKey");
        normalizedObservations = List.copyOf(normalizedObservations);
        reasonCodes = List.copyOf(reasonCodes);
        unresolvedQuestions = List.copyOf(unresolvedQuestions);
        Objects.requireNonNull(mappingVersion, "mappingVersion");
        sourceReferences = List.copyOf(sourceReferences);
        evidenceReferences = List.copyOf(evidenceReferences);
        conflictReferences = List.copyOf(conflictReferences);
    }
}