package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Assessment input is a snapshot; duplicate observations are intentionally retained. */
public record AssessmentContext(
        String assessmentId,
        LocalDate assessmentDate,
        String assessmentScope,
        String evaluatorVersion,
        Map<FactKey, List<FactObservation>> observations) {
    public AssessmentContext {
        if (assessmentId == null || assessmentId.isBlank()) throw new IllegalArgumentException("assessmentId is required");
        Objects.requireNonNull(assessmentDate, "assessmentDate");
        if (assessmentScope == null || assessmentScope.isBlank()) throw new IllegalArgumentException("assessmentScope is required");
        if (evaluatorVersion == null || evaluatorVersion.isBlank()) throw new IllegalArgumentException("evaluatorVersion is required");
        Objects.requireNonNull(observations, "observations");
        var copy = new java.util.EnumMap<FactKey, List<FactObservation>>(FactKey.class);
        observations.forEach((key, values) -> {
            if (values.stream().anyMatch(v -> v.key() != key)) throw new IllegalArgumentException("Observation key mismatch");
            copy.put(key, List.copyOf(values));
        });
        observations = java.util.Collections.unmodifiableMap(copy);
    }
}
