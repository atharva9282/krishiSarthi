package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import java.util.List;
import java.util.Objects;

public record ApplicabilityDecision(ApplicabilityStatus status, List<String> reasonCodes, String explanation) {
    public ApplicabilityDecision {
        Objects.requireNonNull(status, "status");
        reasonCodes = List.copyOf(reasonCodes);
        if (explanation == null || explanation.isBlank()) throw new IllegalArgumentException("explanation is required");
    }
    public static ApplicabilityDecision applicable() { return new ApplicabilityDecision(ApplicabilityStatus.APPLICABLE, List.of("APPLICABILITY_ESTABLISHED"), "Rule applicability is established by the supplied assessment context."); }
    public static ApplicabilityDecision unresolved(String reason, String explanation) { return new ApplicabilityDecision(ApplicabilityStatus.UNRESOLVED, List.of(reason), explanation); }
}
