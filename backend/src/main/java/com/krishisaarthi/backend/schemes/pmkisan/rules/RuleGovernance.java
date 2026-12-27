package com.krishisaarthi.backend.schemes.pmkisan.rules;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DateWindow;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Governance metadata only. Approval references must be supplied by the release owner. */
public record RuleGovernance(Lifecycle lifecycle, boolean executable, Optional<ApprovedRelease> release,
                             Applicability applicability, Dependencies dependencies,
                             List<String> unresolvedQuestions) {
    public RuleGovernance {
        Objects.requireNonNull(lifecycle, "lifecycle");
        Objects.requireNonNull(release, "release");
        Objects.requireNonNull(applicability, "applicability");
        Objects.requireNonNull(dependencies, "dependencies");
        unresolvedQuestions = List.copyOf(unresolvedQuestions);
        if (unresolvedQuestions.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Blank unresolved question");
        }
        if (executable && lifecycle != Lifecycle.ACTIVE) {
            throw new IllegalArgumentException("Only an active definition can be executable");
        }
        if ((lifecycle == Lifecycle.APPROVED || lifecycle == Lifecycle.ACTIVE) && release.isEmpty()) {
            throw new IllegalArgumentException("Approved release reference required");
        }
        if (lifecycle == Lifecycle.ACTIVE && (!applicability.established()
                || !dependencies.reviewed() || !unresolvedQuestions.isEmpty())) {
            throw new IllegalArgumentException("Active rules require resolved applicability and dependencies");
        }
    }

    public static RuleGovernance draft() {
        return new RuleGovernance(Lifecycle.DRAFT, false, Optional.empty(),
                new Applicability(false, Set.of(), DateWindow.unknown(), List.of()),
                new Dependencies(false, Set.of(), Set.of()),
                List.of("Release approval and applicability remain unestablished"));
    }

    public enum Lifecycle { DRAFT, REVIEWED, APPROVED, ACTIVE, SUPERSEDED }

    public record ApprovedRelease(String id, String approvalReference, Instant approvedAt) {
        public ApprovedRelease {
            if (id == null || id.isBlank() || approvalReference == null || approvalReference.isBlank()) {
                throw new IllegalArgumentException("Release and approval reference required");
            }
            Objects.requireNonNull(approvedAt, "approvedAt");
        }
    }

    public record Applicability(boolean reviewed, Set<String> jurisdictions, DateWindow period,
                                List<String> evidenceReferences) {
        public Applicability {
            jurisdictions = Set.copyOf(jurisdictions);
            Objects.requireNonNull(period, "period");
            evidenceReferences = List.copyOf(evidenceReferences);
            if (jurisdictions.stream().anyMatch(String::isBlank)
                    || evidenceReferences.stream().anyMatch(String::isBlank)) {
                throw new IllegalArgumentException("Blank applicability metadata");
            }
        }

        public boolean established() {
            return reviewed && !jurisdictions.isEmpty() && period.from().isPresent() && period.to().isPresent()
                    && !evidenceReferences.isEmpty();
        }
    }

    /** An unreviewed empty set does not establish that no exceptions exist. */
    public record Dependencies(boolean reviewed, Set<RuleId> materialExceptions, Set<RuleId> dependencies) {
        public Dependencies {
            materialExceptions = Set.copyOf(materialExceptions);
            dependencies = Set.copyOf(dependencies);
        }
    }
}
