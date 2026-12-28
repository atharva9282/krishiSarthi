package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** One correction entry in a correction chain. Original results are never mutated. */
public record CorrectionRecord(
        String originalResultId,
        String correctedResultId,
        String predecessorReference,
        Optional<String> correctionReason,
        String originalMappingVersion,
        String correctedMappingVersion,
        List<String> originalEvidenceReferences,
        List<String> correctedEvidenceReferences,
        Instant correctedAt) {
    public CorrectionRecord {
        require(originalResultId, "originalResultId");
        require(correctedResultId, "correctedResultId");
        require(predecessorReference, "predecessorReference");
        requireNonNull(correctionReason, "correctionReason");
        require(originalMappingVersion, "originalMappingVersion");
        require(correctedMappingVersion, "correctedMappingVersion");
        originalEvidenceReferences = List.copyOf(requireNonNull(originalEvidenceReferences, "originalEvidenceReferences"));
        correctedEvidenceReferences = List.copyOf(requireNonNull(correctedEvidenceReferences, "correctedEvidenceReferences"));
        requireNonNull(correctedAt, "correctedAt");
    }

    private static <T> T requireNonNull(T value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value;
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}