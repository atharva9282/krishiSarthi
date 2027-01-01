package com.krishisaarthi.backend.assistant.dto;

import java.time.LocalDate;

/**
 * Inspection view of a single retrieved chunk without raw embedding vectors or secrets.
 */
public record DebugRetrievedChunkDto(
        int rank,
        String chunkId,
        String documentId,
        String documentTitle,
        String sourceName,
        String officialSourceUrl,
        String documentVersion,
        int pageNumber,
        String section,
        LocalDate lastVerifiedDate,
        boolean active,
        double similarityScore,
        boolean passesConfiguredThreshold,
        String text
) {
}
