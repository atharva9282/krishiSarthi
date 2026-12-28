package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import java.util.Objects;

/** Opaque release identity and version that owns a mapping at a point in time. */
public record MappingRelease(
        String releaseReference,
        String releaseVersion) {
    public MappingRelease {
        require(releaseReference, "releaseReference");
        require(releaseVersion, "releaseVersion");
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }

    public boolean matches(MappingRelease other) {
        return Objects.equals(releaseReference, other.releaseReference())
                && Objects.equals(releaseVersion, other.releaseVersion());
    }
}