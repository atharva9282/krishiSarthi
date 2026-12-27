package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record AssessmentContext(
        String assessmentId,
        LocalDate assessmentDate,
        Instant observationCutoff,
        String jurisdiction,
        String assessmentScope,
        String evaluatorId,
        String evaluatorVersion,
        String normalizerVersion,
        Map<FactKey, List<FactObservation>> observations) {
    public AssessmentContext {
        require(assessmentId, "assessmentId");
        Objects.requireNonNull(assessmentDate, "assessmentDate");
        Objects.requireNonNull(observationCutoff, "observationCutoff");
        require(jurisdiction, "jurisdiction");
        require(assessmentScope, "assessmentScope");
        require(evaluatorId, "evaluatorId");
        require(evaluatorVersion, "evaluatorVersion");
        require(normalizerVersion, "normalizerVersion");
        Objects.requireNonNull(observations, "observations");
        var copy = new EnumMap<FactKey, List<FactObservation>>(FactKey.class);
        observations.forEach((key, values) -> {
            if (values.stream().anyMatch(v -> v.key() != key)) throw new IllegalArgumentException("Observation key mismatch");
            copy.put(key, values.stream().sorted(java.util.Comparator.comparing(FactObservation::factReference)).toList());
        });
        observations = Collections.unmodifiableMap(copy);
    }
    private static void require(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }
}