package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import java.util.Objects;

/** A structural lineage warning; no issue selects an authoritative evidence version. */
public record EvidenceLineageIssue(Type type, String observationId, String relatedId, String detail) {
    public EvidenceLineageIssue {
        Objects.requireNonNull(type, "type");
        if (observationId == null || observationId.isBlank() || relatedId == null || relatedId.isBlank()
                || detail == null || detail.isBlank()) throw new IllegalArgumentException("Lineage issue fields are required");
    }

    public enum Type {
        DUPLICATE_OBSERVATION_ID,
        PREDECESSOR_NOT_IN_INPUT,
        CONFLICTING_CLAIMS,
        CYCLE
    }
}
