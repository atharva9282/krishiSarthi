package com.krishisaarthi.backend.knowledge.storage;

import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.dto.VectorSearchQuery;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe in-memory {@link VectorStoreRepository} using exact cosine similarity.
 *
 * <p><strong>Milestone limitation:</strong> All indexed chunks and embeddings live in RAM
 * and are <strong>lost when the application restarts</strong>. Replace this bean with a
 * PostgreSQL/pgvector implementation of {@link VectorStoreRepository} when PostgreSQL is ready.
 */
@Repository
@Profile("in-memory")
public class InMemoryVectorStoreRepository implements VectorStoreRepository {

    private final Map<String, List<VectorChunkRecord>> chunksByDocumentId = new HashMap<>();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private Integer expectedDimension;

    @Override
    public void upsertDocumentChunks(String documentId, List<VectorChunkRecord> chunks) {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException("Document ID must not be null or blank");
        }
        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalArgumentException("Chunks list must not be null or empty");
        }

        String normalizedDocumentId = documentId.strip();
        Set<String> seenChunkIds = new HashSet<>();
        Integer batchDimension = null;

        for (VectorChunkRecord record : chunks) {
            if (record == null) {
                throw new IllegalArgumentException("Chunk record must not be null");
            }
            if (!normalizedDocumentId.equals(record.metadata().documentId())) {
                throw new IllegalArgumentException(
                        "Chunk record document ID does not match target document ID: " + normalizedDocumentId
                );
            }
            if (batchDimension == null) {
                batchDimension = record.dimension();
            } else if (record.dimension() != batchDimension) {
                throw new IllegalArgumentException(
                        "Inconsistent vector dimension in batch: expected "
                                + batchDimension + " but got " + record.dimension()
                );
            }
            if (!seenChunkIds.add(record.chunkId())) {
                throw new IllegalArgumentException("Duplicate chunk ID in batch: " + record.chunkId());
            }
        }

        List<VectorChunkRecord> copy = List.copyOf(chunks);

        lock.writeLock().lock();
        try {
            if (expectedDimension != null && expectedDimension != batchDimension) {
                // Allow re-setting dimension only when replacing the sole remaining document
                boolean replacingSoleDocument = chunksByDocumentId.size() == 1
                        && chunksByDocumentId.containsKey(normalizedDocumentId);
                if (!replacingSoleDocument) {
                    throw new IllegalArgumentException(
                            "Vector dimension mismatch: store expects "
                                    + expectedDimension + " but got " + batchDimension
                    );
                }
            }
            chunksByDocumentId.put(normalizedDocumentId, copy);
            expectedDimension = batchDimension;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public int deleteByDocumentId(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return 0;
        }

        lock.writeLock().lock();
        try {
            List<VectorChunkRecord> removed = chunksByDocumentId.remove(documentId.strip());
            if (chunksByDocumentId.isEmpty()) {
                expectedDimension = null;
            }
            return removed == null ? 0 : removed.size();
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public List<RetrievedChunk> similaritySearch(VectorSearchQuery query) {
        if (query == null) {
            throw new IllegalArgumentException("Vector search query must not be null");
        }

        float[] queryVector = query.queryEmbedding();

        lock.readLock().lock();
        try {
            if (chunksByDocumentId.isEmpty()) {
                return List.of();
            }
            if (expectedDimension != null && queryVector.length != expectedDimension) {
                throw new IllegalArgumentException(
                        "Query vector dimension mismatch: store expects "
                                + expectedDimension + " but got " + queryVector.length
                );
            }

            List<RetrievedChunk> matches = new ArrayList<>();
            for (List<VectorChunkRecord> documentChunks : chunksByDocumentId.values()) {
                for (VectorChunkRecord record : documentChunks) {
                    if (!matchesFilters(record.metadata(), query)) {
                        continue;
                    }
                    double score = cosineSimilarity(queryVector, record.embedding());
                    if (score >= query.minSimilarityThreshold()) {
                        matches.add(new RetrievedChunk(record, score));
                    }
                }
            }

            matches.sort(Comparator.comparingDouble(RetrievedChunk::similarityScore).reversed());
            int limit = Math.min(query.topK(), matches.size());
            return List.copyOf(matches.subList(0, limit));
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public int countByDocumentId(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return 0;
        }
        lock.readLock().lock();
        try {
            List<VectorChunkRecord> records = chunksByDocumentId.get(documentId.strip());
            return records == null ? 0 : records.size();
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public long countAll() {
        lock.readLock().lock();
        try {
            long total = 0;
            for (List<VectorChunkRecord> records : chunksByDocumentId.values()) {
                total += records.size();
            }
            return total;
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public Optional<Integer> getConfiguredDimension() {
        lock.readLock().lock();
        try {
            return Optional.ofNullable(expectedDimension);
        } finally {
            lock.readLock().unlock();
        }
    }

    private boolean matchesFilters(DocumentMetadata metadata, VectorSearchQuery query) {
        if (query.activeOnly() && !metadata.active()) {
            return false;
        }
        if (query.sourceFilter() != null && metadata.source() != query.sourceFilter()) {
            return false;
        }
        if (query.categoryFilter() != null
                && !metadata.category().equalsIgnoreCase(query.categoryFilter())) {
            return false;
        }
        return true;
    }

    static double cosineSimilarity(float[] a, float[] b) {
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            double va = a[i];
            double vb = b[i];
            dot += va * vb;
            normA += va * va;
            normB += vb * vb;
        }
        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        double similarity = dot / (Math.sqrt(normA) * Math.sqrt(normB));
        return Math.max(-1.0, Math.min(1.0, similarity));
    }
}
