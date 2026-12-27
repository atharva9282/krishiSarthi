package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import java.util.List;

public record EvaluationDecision(EvaluationStatus status, List<String> reasonCodes, String explanation,
                                 List<String> unresolvedQuestions) {
    public EvaluationDecision {
        reasonCodes = List.copyOf(reasonCodes);
        if (explanation == null || explanation.isBlank()) throw new IllegalArgumentException("explanation is required");
        unresolvedQuestions = List.copyOf(unresolvedQuestions);
    }
}
