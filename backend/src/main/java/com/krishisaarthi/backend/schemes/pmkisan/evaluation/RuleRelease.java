package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDefinition;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public record RuleRelease(
        RuleId ruleId,
        RuleDefinition definition,
        String releaseReference,
        String releaseVersion,
        Lifecycle lifecycle,
        boolean executionPermitted,
        String approvalReference,
        LocalDate approvedAt,
        Optional<LocalDate> effectiveFrom,
        Optional<LocalDate> effectiveTo,
        List<String> unresolvedGovernanceQuestions,
        List<RuleId> dependencies,
        Set<FactKey> requiredFacts,
        String evaluatorId,
        String evaluatorVersion,
        String definitionVersion,
        ApplicabilityPolicy applicabilityPolicy) {
    public RuleRelease {
        Objects.requireNonNull(ruleId, "ruleId");
        Objects.requireNonNull(definition, "definition");
        require(releaseReference, "releaseReference");
        require(releaseVersion, "releaseVersion");
        Objects.requireNonNull(lifecycle, "lifecycle");
        Objects.requireNonNull(approvedAt, "approvedAt");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(effectiveTo, "effectiveTo");
        unresolvedGovernanceQuestions = List.copyOf(unresolvedGovernanceQuestions);
        dependencies = List.copyOf(dependencies);
        requiredFacts = Set.copyOf(requiredFacts);
        require(evaluatorId, "evaluatorId");
        require(evaluatorVersion, "evaluatorVersion");
        require(definitionVersion, "definitionVersion");
        Objects.requireNonNull(applicabilityPolicy, "applicabilityPolicy");
        if (effectiveFrom.isPresent() && effectiveTo.isPresent() && effectiveTo.get().isBefore(effectiveFrom.get())) {
            throw new IllegalArgumentException("Invalid release interval");
        }        if (lifecycle == Lifecycle.ACTIVE && approvalReference.isBlank()) {
            throw new IllegalArgumentException("Active releases require an approval reference");
        }
    }
    private static void require(String value, String name) {
        if (value == null) throw new IllegalArgumentException(name + " is required");
    }
    public enum Lifecycle { DRAFT, IN_REVIEW, APPROVED, ACTIVE, INACTIVE, RETIRED }
    @FunctionalInterface public interface ApplicabilityPolicy {
        ApplicabilityDecision determine(AssessmentContext context);
    }
}