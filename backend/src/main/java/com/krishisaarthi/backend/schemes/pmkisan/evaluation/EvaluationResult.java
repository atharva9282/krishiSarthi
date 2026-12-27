package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record EvaluationResult(
        RuleId ruleId,
        Optional<String> releaseReference,
        EvaluationStatus status,
        ApplicabilityDecision applicability,
        List<String> reasonCodes,
        String explanation,
        List<String> factReferences,
        List<String> evidenceReferences,
        List<String> conflicts,
        List<String> unresolvedQuestions,
        LocalDate assessmentDate,
        String assessmentScope,
        String evaluatorVersion,
        String ruleDefinitionVersion) {
    public EvaluationResult {
        Objects.requireNonNull(ruleId, "ruleId");
        Objects.requireNonNull(releaseReference, "releaseReference");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(applicability, "applicability");
        reasonCodes = List.copyOf(reasonCodes);
        if (explanation == null || explanation.isBlank()) throw new IllegalArgumentException("explanation is required");
        factReferences = List.copyOf(factReferences);
        evidenceReferences = List.copyOf(evidenceReferences);
        conflicts = List.copyOf(conflicts);
        unresolvedQuestions = List.copyOf(unresolvedQuestions);
        Objects.requireNonNull(assessmentDate, "assessmentDate");
        Objects.requireNonNull(assessmentScope, "assessmentScope");
        Objects.requireNonNull(evaluatorVersion, "evaluatorVersion");
        Objects.requireNonNull(ruleDefinitionVersion, "ruleDefinitionVersion");
    }
}
