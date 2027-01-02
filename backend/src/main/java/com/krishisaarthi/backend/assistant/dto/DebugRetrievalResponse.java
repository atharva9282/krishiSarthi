package com.krishisaarthi.backend.assistant.dto;

import java.util.List;

/**
 * Response payload for the development-only retrieval inspection endpoint.
 */
public record DebugRetrievalResponse(
        String query,
        int topK,
        double configuredThreshold,
        double appliedThreshold,
        int rawMatchCount,
        int filteredOutCount,
        boolean knowledgeBaseEmpty,
        int retrievalCount,
        long retrievalLatencyMs,
        List<DebugRetrievedChunkDto> results
) {
}
