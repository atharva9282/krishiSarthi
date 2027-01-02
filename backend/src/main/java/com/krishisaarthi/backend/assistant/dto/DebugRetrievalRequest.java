package com.krishisaarthi.backend.assistant.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for the development-only retrieval inspection endpoint.
 *
 * @param query question text to embed and search
 * @param topK optional maximum number of chunks to return (defaults to configured RAG top-K)
 * @param applyThreshold whether to apply the configured similarity threshold (defaults to {@code false}
 *                       so rankings below the threshold can be inspected)
 * @param minSimilarity optional explicit similarity threshold override in {@code [-1.0, 1.0]}
 */
public record DebugRetrievalRequest(
        @NotBlank(message = "Query is required")
        @Size(max = 2000, message = "Query must not exceed 2000 characters")
        String query,

        @Min(value = 1, message = "topK must be at least 1")
        @Max(value = 20, message = "topK must not exceed 20")
        Integer topK,

        Boolean applyThreshold,

        @DecimalMin(value = "-1.0", message = "minSimilarity must be at least -1.0")
        @DecimalMax(value = "1.0", message = "minSimilarity must not exceed 1.0")
        Double minSimilarity
) {
}
