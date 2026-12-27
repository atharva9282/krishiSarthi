package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Stable identifier for one check instance; it is not a provider integration contract. */
public record EvidenceCheckId(String value) {
    public EvidenceCheckId {
        EvidenceIdentifierValidation.requireToken(value, "evidence check ID");
    }
}
