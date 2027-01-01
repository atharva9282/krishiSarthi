package com.krishisaarthi.backend.knowledge.repository;

import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory {@link DocumentMetadataRepository}.
 *
 * <p><strong>Milestone limitation:</strong> Metadata is stored in memory only and
 * will be lost when the application restarts. Replace with a PostgreSQL/JPA
 * adapter once database persistence is enabled.
 */
@Repository
@Profile("in-memory")
public class InMemoryDocumentMetadataRepository implements DocumentMetadataRepository {

    private final Map<String, DocumentMetadata> documentsById = new ConcurrentHashMap<>();

    @Override
    public DocumentMetadata save(DocumentMetadata metadata) {
        if (metadata == null) {
            throw new IllegalArgumentException("Document metadata must not be null");
        }
        documentsById.put(metadata.documentId(), metadata);
        return metadata;
    }

    @Override
    public Optional<DocumentMetadata> findById(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(documentsById.get(documentId.strip()));
    }

    @Override
    public Optional<DocumentMetadata> findActiveByChecksum(String checksum) {
        if (checksum == null || checksum.isBlank()) {
            return Optional.empty();
        }
        return documentsById.values().stream()
                .filter(DocumentMetadata::active)
                .filter(doc -> checksum.equals(doc.contentChecksum()))
                .findFirst();
    }

    @Override
    public List<DocumentMetadata> findAll() {
        return documentsById.values().stream()
                .sorted(Comparator.comparing(DocumentMetadata::title, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    public List<DocumentMetadata> findAllActive() {
        return documentsById.values().stream()
                .filter(DocumentMetadata::active)
                .sorted(Comparator.comparing(DocumentMetadata::title, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    public boolean deleteById(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return false;
        }
        return documentsById.remove(documentId.strip()) != null;
    }
}
