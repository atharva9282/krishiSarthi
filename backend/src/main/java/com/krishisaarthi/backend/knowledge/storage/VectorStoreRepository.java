package com.krishisaarthi.backend.knowledge.storage;

import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.dto.VectorSearchQuery;

import java.util.List;
import java.util.Optional;

/**
 * Storage abstraction for chunk embeddings and metadata.
 *
 * <p>Currently implemented by {@link InMemoryVectorStoreRepository}. A future
 * PostgreSQL/pgvector adapter should implement this exact interface (delegating
 * persistence and cosine similarity search to {@code pgvector} with an HNSW index).
 */
public interface VectorStoreRepository {

    /**
     * Atomically stores or replaces all indexed chunks for a given document ID.
     * Prevents duplicate indexing when re-ingesting an updated document.
     *
     * @param documentId identifier of the owning document
     * @param chunks ordered chunk records belonging strictly to {@code documentId}
     */
    void upsertDocumentChunks(String documentId, List<VectorChunkRecord> chunks);

    /**
     * Deletes all indexed chunks belonging to the given document ID.
     *
     * @param documentId document identifier
     * @return number of chunks removed
     */
    int deleteByDocumentId(String documentId);

    /**
     * Retrieves up to {@code query.topK()} chunks ordered by descending cosine similarity
     * whose score meets or exceeds {@code query.minSimilarityThreshold()}.
     *
     * @param query similarity search request
     * @return matching chunks with computed similarity scores
     */
    List<RetrievedChunk> similaritySearch(VectorSearchQuery query);

    int countByDocumentId(String documentId);

    long countAll();

    Optional<Integer> getConfiguredDimension();
}
