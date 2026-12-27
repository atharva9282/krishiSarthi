package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleSourceReference;
import java.time.Instant;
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
        Instant observationCutoff,
        String jurisdiction,
        String assessmentScope,
        String evaluatorId,
        String evaluatorVersion,
        String normalizerVersion,
        String releaseVersion,
        String ruleDefinitionVersion,
        List<RuleSourceReference> sourceReferences) {
    public EvaluationResult {
        Objects.requireNonNull(ruleId, "ruleId");
        Objects.requireNonNull(releaseReference, "releaseReference");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(applicability, "applicability");
        reasonCodes = List.copyOf(reasonCodes);
        if (explanation == null || explanation.isBlank()) throw new IllegalArgumentException("explanation is required");
        factReferences = factReferences.stream().distinct().sorted().toList();
        evidenceReferences = evidenceReferences.stream().distinct().sorted().toList();
        conflicts = conflicts.stream().distinct().sorted().toList();
        unresolvedQuestions = List.copyOf(unresolvedQuestions);
        Objects.requireNonNull(assessmentDate, "assessmentDate");
        Objects.requireNonNull(observationCutoff, "observationCutoff");
        Objects.requireNonNull(jurisdiction, "jurisdiction");
        Objects.requireNonNull(assessmentScope, "assessmentScope");
        Objects.requireNonNull(evaluatorId, "evaluatorId");
        Objects.requireNonNull(evaluatorVersion, "evaluatorVersion");
        Objects.requireNonNull(normalizerVersion, "normalizerVersion");
        Objects.requireNonNull(releaseVersion, "releaseVersion");
        Objects.requireNonNull(ruleDefinitionVersion, "ruleDefinitionVersion");
        sourceReferences = List.copyOf(sourceReferences);
    }
}