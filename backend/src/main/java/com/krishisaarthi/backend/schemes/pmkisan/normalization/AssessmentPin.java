package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import java.util.Optional;

/** Binds a normalization execution to its exact mapping release and version at assessment time. */
public record AssessmentPin(
        String mappingId,
        String mappingVersion,
        String releaseReference,
        String releaseVersion,
        Optional<String> assessmentReference,
        String normalizerVersion) {
    public AssessmentPin {
        require(mappingId, "mappingId");
        require(mappingVersion, "mappingVersion");
        require(releaseReference, "releaseReference");
        require(releaseVersion, "releaseVersion");
        if (assessmentReference == null) {
            throw new IllegalArgumentException("assessmentReference is required");
        }
        require(normalizerVersion, "normalizerVersion");
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }

    public boolean matches(MappingRelease release) {
        return release != null
                && release.releaseReference().equals(releaseReference)
                && release.releaseVersion().equals(releaseVersion);
    }
}