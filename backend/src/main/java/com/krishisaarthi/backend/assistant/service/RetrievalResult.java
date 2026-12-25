package com.krishisaarthi.backend.assistant.service;

import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;

import java.util.List;

/**
 * Result of similarity retrieval after deterministic metadata and active-status filtering.
 */
public record RetrievalResult(
        List<RetrievedChunk> validChunks,
        int rawMatchCount,
        int filteredOutCount,
        double topSimilarityScore,
        double similarityThreshold,
        boolean knowledgeBaseEmpty
) {
    public RetrievalResult {
        validChunks = validChunks == null ? List.of() : List.copyOf(validChunks);
    }
}
