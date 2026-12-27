package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Opaque scheme-local reference to one recorded evidence observation. */
public record EvidenceObservationId(String value) {
    public EvidenceObservationId {
        EvidenceIdentifierValidation.requireToken(value, "evidence observation ID");
    }
}
