package com.krishisaarthi.backend.schemes.pmkisan.aggregation;

import com.krishisaarthi.backend.schemes.pmkisan.domain.EligibilityOutcome;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.EvaluationResult;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record AggregationResult(AggregationStatus status, Optional<EligibilityOutcome> outcome,
                                LocalDate assessmentDate, Instant observationCutoff,
                                String jurisdiction, String assessmentScope, String aggregatorVersion,
                                List<OutcomeReason> reasons, List<RuleId> contributingRuleIds,
                                List<EvaluationResult> ruleEvaluations, List<EvaluationResult> nonSubstantiveObservations) {
    public AggregationResult {
        Objects.requireNonNull(status); Objects.requireNonNull(outcome);
        Objects.requireNonNull(assessmentDate); Objects.requireNonNull(observationCutoff);
        Objects.requireNonNull(jurisdiction); Objects.requireNonNull(assessmentScope);
        Objects.requireNonNull(aggregatorVersion);
        reasons = List.copyOf(reasons);
        contributingRuleIds = contributingRuleIds.stream().distinct().sorted(java.util.Comparator.comparing(RuleId::value)).toList();
        ruleEvaluations = ruleEvaluations.stream().sorted(java.util.Comparator.comparing(r -> r.ruleId().value())).toList();
        nonSubstantiveObservations = List.copyOf(nonSubstantiveObservations);
        if ((status == AggregationStatus.FINAL) != outcome.isPresent()) throw new IllegalArgumentException("Only a final aggregation has an eligibility outcome");
    }
}
