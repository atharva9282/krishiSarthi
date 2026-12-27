package com.krishisaarthi.backend.schemes.pmkisan.aggregation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDimension;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.EvaluationStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/** Explicit, pinned inputs to aggregation. Empty release means no final eligibility result is possible. */
public record AggregationContext(
        LocalDate assessmentDate,
        Instant observationCutoff,
        String jurisdiction,
        String assessmentScope,
        String evaluatorId,
        String evaluatorVersion,
        String normalizerVersion,
        String aggregatorVersion,
        Optional<ReleasePin> approvedRelease,
        Set<RuleId> expectedSubstantiveRules,
        Map<RuleId, RulePlan> rulePlans) {
    public AggregationContext {
        Objects.requireNonNull(assessmentDate, "assessmentDate");
        Objects.requireNonNull(observationCutoff, "observationCutoff");
        require(jurisdiction, "jurisdiction"); require(assessmentScope, "assessmentScope");
        require(evaluatorId, "evaluatorId"); require(evaluatorVersion, "evaluatorVersion");
        require(normalizerVersion, "normalizerVersion"); require(aggregatorVersion, "aggregatorVersion");
        Objects.requireNonNull(approvedRelease, "approvedRelease");
        expectedSubstantiveRules = Set.copyOf(expectedSubstantiveRules);
        var sorted = new TreeMap<RuleId, RulePlan>(java.util.Comparator.comparing(RuleId::value));
        sorted.putAll(rulePlans);
        rulePlans = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
    }
    private static void require(String v, String name) { if (v == null || v.isBlank()) throw new IllegalArgumentException(name + " is required"); }

    public record ReleasePin(String reference, String version, boolean approved, String jurisdiction,
                             String assessmentScope, Optional<LocalDate> effectiveFrom, Optional<LocalDate> effectiveTo) {
        public ReleasePin {
            require(reference, "release reference"); require(version, "release version");
            require(jurisdiction, "release jurisdiction"); require(assessmentScope, "release scope");
            Objects.requireNonNull(effectiveFrom, "effectiveFrom"); Objects.requireNonNull(effectiveTo, "effectiveTo");
            if (effectiveFrom.isPresent() && effectiveTo.isPresent() && effectiveTo.get().isBefore(effectiveFrom.get())) throw new IllegalArgumentException("Invalid release interval");
        }
        public boolean appliesTo(AggregationContext context) {
            return jurisdiction.equals(context.jurisdiction()) && assessmentScope.equals(context.assessmentScope())
                    && effectiveFrom.filter(from -> !context.assessmentDate().isBefore(from)).isPresent()
                    && effectiveTo.filter(to -> !context.assessmentDate().isAfter(to)).isPresent();
        }
    }

    /** Mapping is explicit per rule; EvaluationStatus is never interpreted as a legal conclusion by itself. */
    public record RulePlan(RuleDimension dimension, Map<EvaluationStatus, RuleFindingKind> findings,
                           boolean requiredForPositiveCompletion, boolean exclusionsReviewed,
                           boolean dependenciesReviewed, Set<RuleId> dependencies,
                           Set<RuleId> materialExceptions) {
        public RulePlan {
            Objects.requireNonNull(dimension, "dimension");
            var mapping = new EnumMap<EvaluationStatus, RuleFindingKind>(EvaluationStatus.class);
            mapping.putAll(findings);
            findings = Collections.unmodifiableMap(mapping);
            dependencies = Set.copyOf(dependencies);
            materialExceptions = Set.copyOf(materialExceptions);
        }
    }
}
