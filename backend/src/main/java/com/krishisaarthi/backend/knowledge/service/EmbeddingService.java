package com.krishisaarthi.backend.knowledge.service;

import com.krishisaarthi.backend.knowledge.dto.DocumentChunk;
import com.krishisaarthi.backend.knowledge.dto.EmbeddedChunk;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates vector embeddings for document chunks and queries using Spring AI's {@link EmbeddingModel}.
 */
@Service
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;

    public EmbeddingService(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    /**
     * Generates an embedding vector for the given document chunk's text content.
     *
     * @param chunk document chunk to embed
     * @return immutable result containing the original chunk, embedding vector, and dimension
     */
    public EmbeddedChunk embed(DocumentChunk chunk) {
        if (chunk == null) {
            throw new IllegalArgumentException("Document chunk must not be null");
        }
        if (chunk.content() == null || chunk.content().isBlank()) {
            throw new IllegalArgumentException("Document chunk content must not be null or blank");
        }

        float[] vector = generateValidatedVector(chunk.content());
        return new EmbeddedChunk(chunk, vector, vector.length);
    }

    /**
     * Generates embeddings for all chunks while enforcing consistent vector dimensionality.
     *
     * @param chunks ordered document chunks to embed
     * @return immutable list of embedded chunks preserving order and metadata
     */
    public List<EmbeddedChunk> embedAll(List<DocumentChunk> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalArgumentException("Document chunks must not be null or empty");
        }

        List<String> contents = new ArrayList<>(chunks.size());
        for (DocumentChunk chunk : chunks) {
            if (chunk == null) {
                throw new IllegalArgumentException("Document chunk must not be null");
            }
            if (chunk.content() == null || chunk.content().isBlank()) {
                throw new IllegalArgumentException("Document chunk content must not be null or blank");
            }
            contents.add(chunk.content());
        }

        List<float[]> vectors = embeddingModel.embed(contents);
        if (vectors == null || vectors.size() != chunks.size()) {
            throw new IllegalStateException("Embedding model returned an unexpected number of vectors");
        }

        List<EmbeddedChunk> results = new ArrayList<>(chunks.size());
        Integer expectedDimension = null;
        for (int i = 0; i < chunks.size(); i++) {
            float[] vector = validateVector(vectors.get(i));
            if (expectedDimension == null) {
                expectedDimension = vector.length;
            } else if (expectedDimension != vector.length) {
                throw new IllegalStateException(
                        "Inconsistent embedding dimension in batch: expected "
                                + expectedDimension + " but got " + vector.length
                );
            }
            results.add(new EmbeddedChunk(chunks.get(i), vector, vector.length));
        }

        return List.copyOf(results);
    }

    /**
     * Generates a validated embedding vector for a farmer's query.
     *
     * @param query non-blank question text
     * @return validated embedding vector
     */
    public float[] embedQuery(String query) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Query text must not be null or blank");
        }
        return generateValidatedVector(query);
    }

    private float[] generateValidatedVector(String text) {
        return validateVector(embeddingModel.embed(text));
    }

    private float[] validateVector(float[] vector) {
        if (vector == null || vector.length == 0) {
            throw new IllegalStateException("Embedding model returned a null or empty vector");
        }
        for (float value : vector) {
            if (!Float.isFinite(value)) {
                throw new IllegalStateException("Embedding model returned a non-finite vector value");
            }
        }
        return vector;
    }
}
