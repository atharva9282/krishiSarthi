package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** A non-destructive claim linking this observation to a predecessor observation. */
public record EvidenceSupersession(
        String relationshipId,
        EvidenceObservationId predecessorId,
        SupersessionStatus status,
        CorrectionCategory correctionCategory,
        Optional<String> reason,
        Instant recordedAt,
        Optional<String> actorOrProcessReference) {

    public EvidenceSupersession {
        EvidenceIdentifierValidation.requireToken(relationshipId, "relationshipId");
        Objects.requireNonNull(predecessorId, "predecessorId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(correctionCategory, "correctionCategory");
        reason = cleanText(reason, "reason");
        Objects.requireNonNull(recordedAt, "recordedAt");
        actorOrProcessReference = clean(actorOrProcessReference, "actorOrProcessReference");
        actorOrProcessReference.ifPresent(actor -> EvidenceIdentifierValidation.requireToken(actor, "actorOrProcessReference"));
    }

    private static Optional<String> clean(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        return value;
    }

    private static Optional<String> cleanText(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        if (value.filter(String::isBlank).isPresent()) throw new IllegalArgumentException("Blank " + name);
        return value;
    }
}
