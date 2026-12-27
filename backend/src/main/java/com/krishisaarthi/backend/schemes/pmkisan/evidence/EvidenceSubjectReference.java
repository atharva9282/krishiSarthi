package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Opaque reference to the subject named by an evidence observation or check. */
public record EvidenceSubjectReference(String value) {
    public EvidenceSubjectReference {
        EvidenceIdentifierValidation.requireToken(value, "evidence subject reference");
    }
}
