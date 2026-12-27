package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Records only what a named attribution/authenticity assessment established within its scope. */
public record AttributionAssessment(
        AttributionStatus status,
        Optional<String> scopeReference,
        Optional<String> assessmentReference,
        Optional<Instant> assessedAt,
        Optional<String> reason) {

    public AttributionAssessment {
        Objects.requireNonNull(status, "status");
        scopeReference = clean(scopeReference, "scopeReference");
        assessmentReference = clean(assessmentReference, "assessmentReference");
        Objects.requireNonNull(assessedAt, "assessedAt");
        reason = cleanText(reason, "reason");
        if (status == AttributionStatus.NOT_ASSESSED) {
            if (scopeReference.isPresent() || assessmentReference.isPresent() || assessedAt.isPresent()) {
                throw new IllegalArgumentException("NOT_ASSESSED cannot carry a completed assessment reference");
            }
        } else if (scopeReference.isEmpty() || assessmentReference.isEmpty() || assessedAt.isEmpty()) {
            throw new IllegalArgumentException("An assessed attribution status requires scope, reference, and time");
        }
        if (status == AttributionStatus.REJECTED_WITH_REASON && reason.isEmpty()) {
            throw new IllegalArgumentException("REJECTED_WITH_REASON requires a reason");
        }
    }

    private static Optional<String> clean(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        value.ifPresent(v -> EvidenceIdentifierValidation.requireToken(v, name));
        return value;
    }

    private static Optional<String> cleanText(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        if (value.filter(String::isBlank).isPresent()) throw new IllegalArgumentException("Blank " + name);
        return value;
    }
}
