package com.krishisaarthi.backend.knowledge.dto;

import java.time.LocalDate;

/**
 * Validated metadata supplied when uploading a PDF document for ingestion.
 * No source URLs, publication dates, or verification dates are defaulted or invented.
 */
public record IngestDocumentMetadata(
        String documentId,
        String title,
        String sourceName,
        String officialSourceUrl,
        String category,
        String language,
        LocalDate publicationDate,
        LocalDate lastVerifiedDate,
        String documentVersion,
        boolean active
) {
}
