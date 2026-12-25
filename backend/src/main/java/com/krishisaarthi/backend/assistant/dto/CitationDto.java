package com.krishisaarthi.backend.assistant.dto;

import java.time.LocalDate;

/**
 * Verified source citation constructed exclusively by the backend from retrieved document metadata.
 */
public record CitationDto(
        String documentId,
        String documentTitle,
        String sourceName,
        String sourceUrl,
        int pageNumber,
        String section,
        LocalDate lastVerifiedDate
) {
}
