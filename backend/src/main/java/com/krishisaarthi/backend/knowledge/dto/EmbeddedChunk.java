package com.krishisaarthi.backend.knowledge.dto;

import java.util.Arrays;
import java.util.Objects;

/**
 * Immutable result pairing a document chunk with its generated embedding vector.
 *
 * @param chunk original document chunk
 * @param embedding generated dense embedding vector
 * @param dimension number of elements in the embedding vector
 */
public record EmbeddedChunk(
        DocumentChunk chunk,
        float[] embedding,
        int dimension
) {
    public EmbeddedChunk {
        if (chunk == null) {
            throw new IllegalArgumentException("Document chunk must not be null");
        }
        if (embedding == null || embedding.length == 0) {
            throw new IllegalArgumentException("Embedding vector must not be null or empty");
        }
        embedding = embedding.clone();
        if (dimension != embedding.length) {
            throw new IllegalArgumentException("Embedding dimension must match embedding length");
        }
    }

    @Override
    public float[] embedding() {
        return embedding.clone();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof EmbeddedChunk that)) {
            return false;
        }
        return dimension == that.dimension
                && Objects.equals(chunk, that.chunk)
                && Arrays.equals(embedding, that.embedding);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(chunk, dimension) + Arrays.hashCode(embedding);
    }

    @Override
    public String toString() {
        return "EmbeddedChunk[chunk=" + chunk + ", dimension=" + dimension + "]";
    }
}
