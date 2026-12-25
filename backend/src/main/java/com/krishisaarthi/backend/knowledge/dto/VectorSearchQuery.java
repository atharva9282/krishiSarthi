package com.krishisaarthi.backend.knowledge.dto;

import com.krishisaarthi.backend.knowledge.model.KnowledgeSource;

import java.util.Arrays;
import java.util.Objects;

/**
 * Immutable search parameters for cosine similarity retrieval.
 *
 * @param queryEmbedding embedding vector for the user's question
 * @param topK maximum number of chunks to return
 * @param minSimilarityThreshold minimum cosine similarity score required
 * @param activeOnly whether to exclude chunks from inactive documents
 * @param sourceFilter optional filter restricting results to a single verified source
 * @param categoryFilter optional case-insensitive category filter
 */
public record VectorSearchQuery(
        float[] queryEmbedding,
        int topK,
        double minSimilarityThreshold,
        boolean activeOnly,
        KnowledgeSource sourceFilter,
        String categoryFilter
) {
    public static final int DEFAULT_TOP_K = 5;
    public static final double DEFAULT_MIN_SIMILARITY = 0.65;

    public VectorSearchQuery {
        if (queryEmbedding == null || queryEmbedding.length == 0) {
            throw new IllegalArgumentException("Query embedding must not be null or empty");
        }
        for (float value : queryEmbedding) {
            if (!Float.isFinite(value)) {
                throw new IllegalArgumentException("Query embedding must contain only finite numbers");
            }
        }
        if (topK <= 0) {
            throw new IllegalArgumentException("topK must be positive");
        }
        if (!Double.isFinite(minSimilarityThreshold)
                || minSimilarityThreshold < -1.0
                || minSimilarityThreshold > 1.0) {
            throw new IllegalArgumentException("Minimum similarity threshold must be within [-1.0, 1.0]");
        }
        queryEmbedding = queryEmbedding.clone();
        categoryFilter = (categoryFilter == null || categoryFilter.isBlank())
                ? null
                : categoryFilter.strip();
    }

    public VectorSearchQuery(float[] queryEmbedding, int topK, double minSimilarityThreshold) {
        this(queryEmbedding, topK, minSimilarityThreshold, true, null, null);
    }

    @Override
    public float[] queryEmbedding() {
        return queryEmbedding.clone();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof VectorSearchQuery that)) {
            return false;
        }
        return topK == that.topK
                && Double.compare(minSimilarityThreshold, that.minSimilarityThreshold) == 0
                && activeOnly == that.activeOnly
                && sourceFilter == that.sourceFilter
                && Objects.equals(categoryFilter, that.categoryFilter)
                && Arrays.equals(queryEmbedding, that.queryEmbedding);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(topK, minSimilarityThreshold, activeOnly, sourceFilter, categoryFilter)
                + Arrays.hashCode(queryEmbedding);
    }
}
