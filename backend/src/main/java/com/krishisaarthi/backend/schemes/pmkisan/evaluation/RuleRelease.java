package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** A release supplied by the approved governance boundary; catalogue metadata alone cannot create one. */
public record RuleRelease(
        RuleId ruleId,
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
        ApplicabilityPolicy applicabilityPolicy) {
    public RuleRelease {
        Objects.requireNonNull(ruleId, "ruleId");
        if (releaseReference == null || releaseReference.isBlank()) throw new IllegalArgumentException("releaseReference is required");
        if (releaseVersion == null || releaseVersion.isBlank()) throw new IllegalArgumentException("releaseVersion is required");
        Objects.requireNonNull(lifecycle, "lifecycle");
        if (approvalReference == null || approvalReference.isBlank()) throw new IllegalArgumentException("approvalReference is required");
        Objects.requireNonNull(approvedAt, "approvedAt");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(effectiveTo, "effectiveTo");
        if (effectiveFrom.isPresent() && effectiveTo.isPresent() && effectiveTo.get().isBefore(effectiveFrom.get())) throw new IllegalArgumentException("Invalid release interval");
        unresolvedGovernanceQuestions = List.copyOf(unresolvedGovernanceQuestions);
        dependencies = List.copyOf(dependencies);
        Objects.requireNonNull(applicabilityPolicy, "applicabilityPolicy");
    }
    public enum Lifecycle { DRAFT, IN_REVIEW, APPROVED, ACTIVE, INACTIVE, RETIRED }
    @FunctionalInterface public interface ApplicabilityPolicy { ApplicabilityDecision determine(AssessmentContext context); }
}
