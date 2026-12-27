package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Opaque reference to the subject named by an evidence observation or check. */
public record EvidenceSubjectReference(String value) {
    public EvidenceSubjectReference {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Evidence subject reference is required");
        }
    }
}
