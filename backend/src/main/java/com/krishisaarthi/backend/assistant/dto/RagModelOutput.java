package com.krishisaarthi.backend.assistant.dto;

import java.util.List;

/**
 * Internal structured output schema requested from Gemini via Spring AI.
 * Citation metadata is NEVER accepted from this record; only evidence IDs are validated server-side.
 */
public record RagModelOutput(
        String answer,
        List<String> citedEvidenceIds,
        boolean sufficientEvidence,
        boolean needsClarification,
        boolean needsEscalation
) {
    public RagModelOutput {
        citedEvidenceIds = citedEvidenceIds == null ? List.of() : List.copyOf(citedEvidenceIds);
    }
}
