package com.krishisaarthi.backend.knowledge.repository;

import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;

import java.util.List;
import java.util.Optional;

/**
 * Persistence abstraction for official agricultural knowledge document metadata.
 *
 * <p>Currently backed by an in-memory store; designed so a PostgreSQL/JPA
 * implementation can replace it without changing callers.
 */
public interface DocumentMetadataRepository {

    DocumentMetadata save(DocumentMetadata metadata);

    default DocumentMetadata saveWithContent(DocumentMetadata metadata, String originalFilename, byte[] fileContent) {
        return save(metadata);
    }

    Optional<DocumentMetadata> findById(String documentId);

    Optional<DocumentMetadata> findActiveByChecksum(String checksum);

    default Optional<byte[]> findFileContentById(String documentId) {
        return Optional.empty();
    }

    List<DocumentMetadata> findAll();

    List<DocumentMetadata> findAllActive();

    boolean deleteById(String documentId);
}
