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
        require(relationshipId, "relationshipId");
        Objects.requireNonNull(predecessorId, "predecessorId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(correctionCategory, "correctionCategory");
        reason = clean(reason, "reason");
        Objects.requireNonNull(recordedAt, "recordedAt");
        actorOrProcessReference = clean(actorOrProcessReference, "actorOrProcessReference");
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }

    private static Optional<String> clean(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        if (value.filter(String::isBlank).isPresent()) throw new IllegalArgumentException("Blank " + name);
        return value;
    }
}
