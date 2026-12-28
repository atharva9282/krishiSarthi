package com.krishisaarthi.backend.schemes.pmkisan.domain;

/** Opaque reference to an immutable version supplied by its owning system. */
public record VersionReference(String subjectId, String version) {
    public VersionReference {
        if (subjectId == null || subjectId.isBlank() || version == null || version.isBlank()) {
            throw new IllegalArgumentException("Subject and version are required");
        }
    }
}
