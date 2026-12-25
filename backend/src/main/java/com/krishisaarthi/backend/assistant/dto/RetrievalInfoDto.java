package com.krishisaarthi.backend.assistant.dto;

/**
 * Retrieval diagnostics attached to assistant responses.
 *
 * @param retrievedChunkCount number of verified chunks supplied to Gemini as evidence
 * @param filteredOutCount number of candidate chunks rejected because they were inactive or lacked valid metadata
 * @param topSimilarityScore highest cosine similarity among valid retrieved chunks ({@code 0.0} when none)
 * @param similarityThreshold configured minimum cosine similarity threshold
 * @param grounded {@code true} only when sufficient verified evidence and valid citations back the answer
 * @param status deterministic retrieval/grounding status code
 */
public record RetrievalInfoDto(
        int retrievedChunkCount,
        int filteredOutCount,
        double topSimilarityScore,
        double similarityThreshold,
        boolean grounded,
        String status
) {
}
