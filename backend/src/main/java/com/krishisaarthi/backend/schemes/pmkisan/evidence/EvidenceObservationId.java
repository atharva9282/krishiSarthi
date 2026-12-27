package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Opaque scheme-local reference to one recorded evidence observation. */
public record EvidenceObservationId(String value) {
    public EvidenceObservationId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Evidence observation ID is required");
        }
    }
}
