package com.krishisaarthi.backend.assistant.dto;

import java.util.List;

/**
 * Response payload returned by the KrishiSaarthi RAG assistant.
 */
public record ChatResponse(
        String answer,
        String language,
        List<CitationDto> citations,
        boolean needsClarification,
        boolean needsEscalation,
        RetrievalInfoDto retrievalInfo
) {
    public ChatResponse {
        citations = citations == null ? List.of() : List.copyOf(citations);
    }
}
