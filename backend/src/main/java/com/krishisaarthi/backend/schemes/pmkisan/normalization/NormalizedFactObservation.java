package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.util.List;
import java.util.Objects;

public record NormalizedFactObservation(
        FactObservation factObservation,
        String evidenceObservationId,
        String mappingId,
        String mappingVersion,
        List<String> supportingCheckIds,
        List<String> supportingEvidenceObservationIds,
        List<String> conflictingEvidenceObservationIds,
        List<String> normalizationReasons) {
    public NormalizedFactObservation {
        Objects.requireNonNull(factObservation, "factObservation");
        require(evidenceObservationId, "evidenceObservationId");
        require(mappingId, "mappingId");
        require(mappingVersion, "mappingVersion");
        supportingCheckIds = List.copyOf(supportingCheckIds);
        supportingEvidenceObservationIds = List.copyOf(supportingEvidenceObservationIds);
        conflictingEvidenceObservationIds = List.copyOf(conflictingEvidenceObservationIds);
        normalizationReasons = List.copyOf(normalizationReasons);
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}