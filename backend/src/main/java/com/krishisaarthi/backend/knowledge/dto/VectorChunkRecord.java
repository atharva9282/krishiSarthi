package com.krishisaarthi.backend.knowledge.dto;

import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;

import java.util.Arrays;
import java.util.Objects;

/**
 * Immutable indexed chunk combining document metadata, chunk coordinates, content, and embedding.
 *
 * @param chunkId unique identifier for the chunk (typically {@code documentId:chunkIndex})
 * @param metadata official document metadata snapshot
 * @param chunkIndex 0-based sequential chunk index within the document
 * @param pageNumber 1-based original PDF page number
 * @param section optional section heading if extracted from the document (may be {@code null})
 * @param content chunk text content
 * @param embedding dense vector representation of {@code content}
 */
public record VectorChunkRecord(
        String chunkId,
        DocumentMetadata metadata,
        int chunkIndex,
        int pageNumber,
        String section,
        String content,
        float[] embedding
) {
    public VectorChunkRecord {
        if (chunkId == null || chunkId.isBlank()) {
            throw new IllegalArgumentException("Chunk ID must not be null or blank");
        }
        if (metadata == null) {
            throw new IllegalArgumentException("Document metadata must not be null");
        }
        if (chunkIndex < 0) {
            throw new IllegalArgumentException("Chunk index must not be negative");
        }
        if (pageNumber <= 0) {
            throw new IllegalArgumentException("Page number must be positive");
        }
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Chunk content must not be null or blank");
        }
        if (embedding == null || embedding.length == 0) {
            throw new IllegalArgumentException("Embedding vector must not be null or empty");
        }
        for (float value : embedding) {
            if (!Float.isFinite(value)) {
                throw new IllegalArgumentException("Embedding vector must contain only finite numbers");
            }
        }
        chunkId = chunkId.strip();
        section = (section == null || section.isBlank()) ? null : section.strip();
        embedding = embedding.clone();
    }

    @Override
    public float[] embedding() {
        return embedding.clone();
    }

    public int dimension() {
        return embedding.length;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof VectorChunkRecord that)) {
            return false;
        }
        return chunkIndex == that.chunkIndex
                && pageNumber == that.pageNumber
                && Objects.equals(chunkId, that.chunkId)
                && Objects.equals(metadata, that.metadata)
                && Objects.equals(section, that.section)
                && Objects.equals(content, that.content)
                && Arrays.equals(embedding, that.embedding);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(chunkId, metadata, chunkIndex, pageNumber, section, content)
                + Arrays.hashCode(embedding);
    }

    @Override
    public String toString() {
        return "VectorChunkRecord[chunkId=" + chunkId
                + ", documentId=" + metadata.documentId()
                + ", pageNumber=" + pageNumber
                + ", dimension=" + embedding.length + "]";
    }
}
