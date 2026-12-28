package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;

/** Structural checks for opaque evidence references; values are never normalized or truncated. */
final class EvidenceIdentifierValidation {
    private EvidenceIdentifierValidation() { }

    static String requireToken(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        if (!value.equals(value.strip())) throw new IllegalArgumentException(name + " cannot have surrounding whitespace");
        if (value.chars().anyMatch(Character::isISOControl)) throw new IllegalArgumentException(name + " cannot contain control characters");
        return value;
    }

    static VersionReference requireReference(VersionReference value, String name) {
        if (value == null) throw new IllegalArgumentException(name + " is required");
        requireToken(value.subjectId(), name + " subject");
        requireToken(value.version(), name + " version");
        return value;
    }
}
