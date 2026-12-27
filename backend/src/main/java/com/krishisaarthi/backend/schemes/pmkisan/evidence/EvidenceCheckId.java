package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Stable identifier for one check instance; it is not a provider integration contract. */
public record EvidenceCheckId(String value) {
    public EvidenceCheckId {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Evidence check ID is required");
    }
}
