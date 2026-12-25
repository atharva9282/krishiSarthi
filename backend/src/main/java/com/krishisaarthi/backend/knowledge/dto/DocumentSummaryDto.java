package com.krishisaarthi.backend.knowledge.dto;

import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;

import java.time.Instant;
import java.time.LocalDate;

/**
 * API response representation of an indexed official knowledge document.
 */
public record DocumentSummaryDto(
        String documentId,
        String title,
        String sourceName,
        String officialSourceUrl,
        String category,
        String language,
        LocalDate publicationDate,
        LocalDate lastVerifiedDate,
        String documentVersion,
        boolean active,
        int chunkCount,
        String contentChecksum,
        Instant indexedAt
) {
    public static DocumentSummaryDto fromMetadata(DocumentMetadata metadata) {
        return new DocumentSummaryDto(
                metadata.documentId(),
                metadata.title(),
                metadata.sourceName(),
                metadata.officialSourceUrl(),
                metadata.category(),
                metadata.language().code(),
                metadata.publicationDate(),
                metadata.lastVerifiedDate(),
                metadata.documentVersion(),
                metadata.active(),
                metadata.chunkCount(),
                metadata.contentChecksum(),
                metadata.indexedAt()
        );
    }
}
