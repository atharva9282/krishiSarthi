package com.krishisaarthi.backend.knowledge.model;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Immutable metadata for an official agricultural knowledge document.
 *
 * <p>Metadata is held in memory for this milestone and designed for a 1:1 mapping
 * to a PostgreSQL table in a future migration.
 *
 * @param documentId unique document identifier
 * @param title official document title
 * @param source verified official agency ({@link KnowledgeSource})
 * @param officialSourceUrl authoritative HTTP/HTTPS source URL supplied by the uploader
 * @param category agricultural domain or scheme category
 * @param language document language
 * @param publicationDate official publication date
 * @param lastVerifiedDate date on which document currency was last verified
 * @param documentVersion version or circular number
 * @param active whether the document is active for retrieval and citations
 * @param contentChecksum SHA-256 hex checksum of the source PDF bytes
 * @param chunkCount number of indexed chunks associated with this document
 * @param indexedAt timestamp when the document was indexed in memory
 */
public record DocumentMetadata(
        String documentId,
        String title,
        KnowledgeSource source,
        String officialSourceUrl,
        String category,
        Language language,
        LocalDate publicationDate,
        LocalDate lastVerifiedDate,
        String documentVersion,
        boolean active,
        String contentChecksum,
        int chunkCount,
        Instant indexedAt
) {
    public DocumentMetadata {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException("Document ID must not be null or blank");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Document title must not be null or blank");
        }
        if (source == null) {
            throw new IllegalArgumentException("Knowledge source must not be null");
        }
        if (!isValidHttpUrl(officialSourceUrl)) {
            throw new IllegalArgumentException("Official source URL must be a valid HTTP/HTTPS URL");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Category must not be null or blank");
        }
        if (language == null) {
            throw new IllegalArgumentException("Language must not be null");
        }
        if (publicationDate == null) {
            throw new IllegalArgumentException("Publication date must not be null");
        }
        if (lastVerifiedDate == null) {
            throw new IllegalArgumentException("Last verified date must not be null");
        }
        if (lastVerifiedDate.isBefore(publicationDate)) {
            throw new IllegalArgumentException("Last verified date cannot be earlier than publication date");
        }
        if (documentVersion == null || documentVersion.isBlank()) {
            throw new IllegalArgumentException("Document version must not be null or blank");
        }
        if (chunkCount < 0) {
            throw new IllegalArgumentException("Chunk count must not be negative");
        }
        documentId = documentId.strip();
        title = title.strip();
        officialSourceUrl = officialSourceUrl.strip();
        category = category.strip();
        documentVersion = documentVersion.strip();
        contentChecksum = contentChecksum == null ? "" : contentChecksum.strip();
    }

    public String sourceName() {
        return source.displayName();
    }

    /**
     * Checks whether all mandatory citation fields are populated and valid.
     */
    public boolean hasCompleteCitationMetadata() {
        return !documentId.isBlank()
                && !title.isBlank()
                && source != null
                && isValidHttpUrl(officialSourceUrl)
                && lastVerifiedDate != null
                && !lastVerifiedDate.isBefore(publicationDate);
    }

    /**
     * Checks whether the document is active and verified for grounded retrieval.
     */
    public boolean isEligibleForCitation(LocalDate referenceDate) {
        return active
                && hasCompleteCitationMetadata()
                && !lastVerifiedDate.isAfter(referenceDate);
    }

    public DocumentMetadata withChunkCountAndIndexedAt(int newChunkCount, Instant newIndexedAt) {
        return new DocumentMetadata(
                documentId,
                title,
                source,
                officialSourceUrl,
                category,
                language,
                publicationDate,
                lastVerifiedDate,
                documentVersion,
                active,
                contentChecksum,
                newChunkCount,
                newIndexedAt
        );
    }

    public static boolean isValidHttpUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        try {
            URI uri = URI.create(url.strip());
            String scheme = uri.getScheme();
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && uri.getHost() != null
                    && !uri.getHost().isBlank();
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
