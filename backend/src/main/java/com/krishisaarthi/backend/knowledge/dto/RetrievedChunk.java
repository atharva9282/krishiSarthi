package com.krishisaarthi.backend.knowledge.dto;

/**
 * A retrieved chunk paired with its computed cosine similarity score.
 *
 * @param chunk matched vector chunk record including document metadata
 * @param similarityScore cosine similarity score in {@code [-1.0, 1.0]}
 */
public record RetrievedChunk(
        VectorChunkRecord chunk,
        double similarityScore
) {
    public RetrievedChunk {
        if (chunk == null) {
            throw new IllegalArgumentException("Retrieved chunk must not be null");
        }
        if (!Double.isFinite(similarityScore) || similarityScore < -1.0 || similarityScore > 1.0) {
            throw new IllegalArgumentException("Similarity score must be finite and within [-1.0, 1.0]");
        }
    }
}
