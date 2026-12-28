package com.krishisaarthi.backend.schemes.pmkisan.aggregation;

import static org.junit.jupiter.api.Assertions.*;

import com.krishisaarthi.backend.schemes.pmkisan.domain.EligibilityOutcome;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.*;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDimension;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;

class AssessmentAggregatorTest {
    private static final RuleId POSITIVE = id(1), EXCLUSION = id(2), EXCEPTION = id(3), ADMIN = id(4), UNKNOWN = id(5);
    private static final LocalDate DATE = LocalDate.of(2025, 2, 4);
    private static final Instant CUTOFF = Instant.parse("2025-02-04T00:00:00Z");
    private final AssessmentAggregator aggregator = new AssessmentAggregator();

    @Test void allApplicableRequirementsAndExclusionsClearedProducesEligible() {
        assertOutcome(EligibilityOutcome.ELIGIBLE, base(), List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.SATISFIED)));
    }
    @Test void explicitlyMappedDisqualifierProducesIneligible() {
        assertOutcome(EligibilityOutcome.INELIGIBLE, base(), List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.NOT_SATISFIED)));
    }
    @Test void missingMaterialEvidenceProducesInsufficientEvidence() {
        assertOutcome(EligibilityOutcome.INSUFFICIENT_EVIDENCE, base(), List.of(result(POSITIVE, EvaluationStatus.INSUFFICIENT_EVIDENCE), result(EXCLUSION, EvaluationStatus.SATISFIED)));
    }
    @Test void conflictingFactsProduceManualReview() {
        assertOutcome(EligibilityOutcome.MANUAL_REVIEW_REQUIRED, base(), List.of(result(POSITIVE, EvaluationStatus.MANUAL_REVIEW_REQUIRED), result(EXCLUSION, EvaluationStatus.SATISFIED)));
    }
    @Test void supportedObjectiveConditionProducesConditional() {
        var c = context(true, Map.of(POSITIVE, positivePlan(Map.of(EvaluationStatus.SATISFIED, RuleFindingKind.OBJECTIVE_CONDITION_OUTSTANDING)), EXCLUSION, exclusionPlan()), Set.of(POSITIVE, EXCLUSION));
        assertOutcome(EligibilityOutcome.CONDITIONAL, c, List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.SATISFIED)));
    }
    @Test void staleEvidenceProducesInsufficientEvidence() {
        var c = context(true, Map.of(POSITIVE, positivePlan(Map.of(EvaluationStatus.INSUFFICIENT_EVIDENCE, RuleFindingKind.EVIDENCE_STALE)), EXCLUSION, exclusionPlan()), Set.of(POSITIVE, EXCLUSION));
        assertOutcome(EligibilityOutcome.INSUFFICIENT_EVIDENCE, c, List.of(result(POSITIVE, EvaluationStatus.INSUFFICIENT_EVIDENCE), result(EXCLUSION, EvaluationStatus.SATISFIED)));
    }
    @Test void unverifiedEvidenceCannotBecomeFalseOrIneligible() {
        var c = context(true, Map.of(POSITIVE, positivePlan(Map.of(EvaluationStatus.INSUFFICIENT_EVIDENCE, RuleFindingKind.REQUIRED_FACT_MISSING)), EXCLUSION, exclusionPlan()), Set.of(POSITIVE, EXCLUSION));
        var r = result(POSITIVE, EvaluationStatus.INSUFFICIENT_EVIDENCE, "EVIDENCE_UNVERIFIED");
        assertOutcome(EligibilityOutcome.INSUFFICIENT_EVIDENCE, c, List.of(r, result(EXCLUSION, EvaluationStatus.SATISFIED)));
    }
    @Test void blockedRuleIsNonAssessableWithoutEligibilityOutcome() {
        var result = aggregator.aggregate(base(), List.of(result(POSITIVE, EvaluationStatus.BLOCKED), result(EXCLUSION, EvaluationStatus.SATISFIED)));
        assertEquals(AggregationStatus.NOT_ASSESSABLE, result.status()); assertTrue(result.outcome().isEmpty());
    }
    @Test void nonExecutableRuleIsNonAssessableWithoutEligibilityOutcome() {
        var result = aggregator.aggregate(base(), List.of(result(POSITIVE, EvaluationStatus.NOT_EXECUTABLE), result(EXCLUSION, EvaluationStatus.SATISFIED)));
        assertEquals(AggregationStatus.NOT_ASSESSABLE, result.status()); assertTrue(result.outcome().isEmpty());
    }
    @Test void missingExpectedResultIsNonAssessable() {
        var result = aggregator.aggregate(base(), List.of(result(POSITIVE, EvaluationStatus.SATISFIED)));
        assertEquals(AggregationStatus.NOT_ASSESSABLE, result.status()); assertTrue(result.outcome().isEmpty());
    }
    @Test void duplicateResultIsInvalidInput() {
        var r = result(POSITIVE, EvaluationStatus.SATISFIED);
        assertEquals(AggregationStatus.INVALID_INPUT, aggregator.aggregate(base(), List.of(r, r, result(EXCLUSION, EvaluationStatus.SATISFIED))).status());
    }
    @Test void unexpectedResultIsInvalidInput() {
        var c = context(true, Map.of(POSITIVE, positivePlan(), EXCLUSION, exclusionPlan()), Set.of(POSITIVE, EXCLUSION));
        assertEquals(AggregationStatus.INVALID_INPUT, aggregator.aggregate(c, List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.SATISFIED), result(UNKNOWN, EvaluationStatus.SATISFIED))).status());
    }
    @Test void mismatchedAssessmentContextIsInvalidInput() {
        var mismatched = new EvaluationResult(POSITIVE, Optional.of("release-1"), EvaluationStatus.SATISFIED,
                ApplicabilityDecision.applicable(), List.of(), "positive established", List.of(), List.of(), List.of(), List.of(), DATE.plusDays(1), CUTOFF, "IN", "scope", "synthetic", "1", "norm-1", "v1", "rule-v1", List.of());
        assertEquals(AggregationStatus.INVALID_INPUT, aggregator.aggregate(base(), List.of(mismatched, result(EXCLUSION, EvaluationStatus.SATISFIED))).status());
    }
    @Test void linkedExceptionThatIsExplicitlyEstablishedClearsPotentialDisqualifier() {
        var plans = new LinkedHashMap<RuleId, AggregationContext.RulePlan>();
        plans.put(POSITIVE, positivePlan()); plans.put(EXCLUSION, new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE,
                Map.of(EvaluationStatus.SATISFIED, RuleFindingKind.DISQUALIFIER_ESTABLISHED), false, true, true, Set.of(), Set.of(EXCEPTION)));
        plans.put(EXCEPTION, new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE,
                Map.of(EvaluationStatus.SATISFIED, RuleFindingKind.EXCEPTION_ESTABLISHED), false, false, true, Set.of(), Set.of()));
        var c = context(true, plans, Set.of(POSITIVE, EXCLUSION, EXCEPTION));
        assertOutcome(EligibilityOutcome.ELIGIBLE, c, List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.SATISFIED), result(EXCEPTION, EvaluationStatus.SATISFIED)));
    }
    @Test void unresolvedLinkedExceptionRequiresManualReview() {
        var plans = new LinkedHashMap<RuleId, AggregationContext.RulePlan>();
        plans.put(POSITIVE, positivePlan()); plans.put(EXCLUSION, new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE,
                Map.of(EvaluationStatus.NOT_SATISFIED, RuleFindingKind.DISQUALIFIER_ESTABLISHED), false, true, true, Set.of(), Set.of(EXCEPTION)));
        plans.put(EXCEPTION, new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE,
                Map.of(EvaluationStatus.INSUFFICIENT_EVIDENCE, RuleFindingKind.REQUIRED_FACT_MISSING), false, false, true, Set.of(), Set.of()));
        var c = context(true, plans, Set.of(POSITIVE, EXCLUSION, EXCEPTION));
        assertOutcome(EligibilityOutcome.MANUAL_REVIEW_REQUIRED, c, List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.NOT_SATISFIED), result(EXCEPTION, EvaluationStatus.INSUFFICIENT_EVIDENCE)));
    }
    @Test void unreviewedDependencyIsNotAssumedSatisfied() {
        var plans = new LinkedHashMap<RuleId, AggregationContext.RulePlan>();
        plans.put(POSITIVE, new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE, positivePlan().findings(), true, false, false, Set.of(EXCLUSION), Set.of()));
        plans.put(EXCLUSION, exclusionPlan());
        var result = aggregator.aggregate(context(true, plans, Set.of(POSITIVE, EXCLUSION)), List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.SATISFIED)));
        assertEquals(AggregationStatus.NOT_ASSESSABLE, result.status());
    }
    @Test void unreviewedEmptyDependencySetIsNotAssumedComplete() {
        var plans = new LinkedHashMap<RuleId, AggregationContext.RulePlan>();
        plans.put(POSITIVE, new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE, positivePlan().findings(), true, false, false, Set.of(), Set.of()));
        plans.put(EXCLUSION, exclusionPlan());
        var result = aggregator.aggregate(context(true, plans, Set.of(POSITIVE, EXCLUSION)), List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.SATISFIED)));
        assertEquals(AggregationStatus.NOT_ASSESSABLE, result.status());
    }
    @Test void missingDependencyResultIsNotAssumedSatisfied() {
        var plans = new LinkedHashMap<RuleId, AggregationContext.RulePlan>();
        plans.put(POSITIVE, new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE, positivePlan().findings(), true, false, true, Set.of(EXCLUSION), Set.of()));
        plans.put(EXCLUSION, exclusionPlan());
        var result = aggregator.aggregate(context(true, plans, Set.of(POSITIVE, EXCLUSION)), List.of(result(POSITIVE, EvaluationStatus.SATISFIED)));
        assertEquals(AggregationStatus.NOT_ASSESSABLE, result.status());
    }
    @Test void unsatisfiedReviewedDependencyIsNotAssumedSatisfied() {
        var plans = new LinkedHashMap<RuleId, AggregationContext.RulePlan>();
        plans.put(POSITIVE, new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE, positivePlan().findings(), true, false, true, Set.of(EXCLUSION), Set.of()));
        plans.put(EXCLUSION, new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE, Map.of(EvaluationStatus.NOT_SATISFIED, RuleFindingKind.DISQUALIFIER_ESTABLISHED), false, true, true, Set.of(), Set.of()));
        var result = aggregator.aggregate(context(true, plans, Set.of(POSITIVE, EXCLUSION)), List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.NOT_SATISFIED)));
        assertEquals(AggregationStatus.NOT_ASSESSABLE, result.status()); assertTrue(result.outcome().isEmpty());
    }
    @Test void materialConflictPrecedesMissingEvidenceAndDisqualifier() {
        var c = base();
        var conflicting = result(EXCLUSION, EvaluationStatus.NOT_SATISFIED, "SOURCE_CONFLICT");
        conflicting = new EvaluationResult(conflicting.ruleId(), conflicting.releaseReference(), conflicting.status(), conflicting.applicability(), conflicting.reasonCodes(), conflicting.explanation(), conflicting.factReferences(), conflicting.evidenceReferences(), List.of("two source values"), List.of(), conflicting.assessmentDate(), conflicting.observationCutoff(), conflicting.jurisdiction(), conflicting.assessmentScope(), conflicting.evaluatorId(), conflicting.evaluatorVersion(), conflicting.normalizerVersion(), conflicting.releaseVersion(), conflicting.ruleDefinitionVersion(), conflicting.sourceReferences());
        assertOutcome(EligibilityOutcome.MANUAL_REVIEW_REQUIRED, c, List.of(result(POSITIVE, EvaluationStatus.INSUFFICIENT_EVIDENCE), conflicting));
    }
    @Test void identicalInputProducesEquivalentResult() {
        var input = List.of(result(EXCLUSION, EvaluationStatus.SATISFIED), result(POSITIVE, EvaluationStatus.SATISFIED));
        assertEquals(aggregator.aggregate(base(), input), aggregator.aggregate(base(), input));
    }
    @Test void reasonAndReferenceOrderingIsStable() {
        var p = result(POSITIVE, EvaluationStatus.MANUAL_REVIEW_REQUIRED, "Z_REASON");
        var e = result(EXCLUSION, EvaluationStatus.SATISFIED, "A_REASON");
        var one = aggregator.aggregate(base(), List.of(p, e)); var two = aggregator.aggregate(base(), List.of(e, p));
        assertEquals(one, two); assertEquals(one.reasons().stream().map(OutcomeReason::code).sorted().toList(), one.reasons().stream().map(OutcomeReason::code).toList());
    }
    @Test void administrativePaymentAndTechnicalResultsArePreservedButDoNotChangeOutcome() {
        var plans = new LinkedHashMap<RuleId, AggregationContext.RulePlan>(); plans.put(POSITIVE, positivePlan()); plans.put(EXCLUSION, exclusionPlan());
        plans.put(ADMIN, new AggregationContext.RulePlan(RuleDimension.PAYMENT, Map.of(), false, false, false, Set.of(), Set.of()));
        var c = context(true, plans, Set.of(POSITIVE, EXCLUSION));
        var admin = result(ADMIN, EvaluationStatus.NOT_SATISFIED);
        var result = aggregator.aggregate(c, List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.SATISFIED), admin));
        assertEquals(Optional.of(EligibilityOutcome.ELIGIBLE), result.outcome()); assertEquals(List.of(admin), result.nonSubstantiveObservations());
    }
    @Test void absentApprovedReleaseProducesConfigurationError() {
        var result = aggregator.aggregate(context(false, base().rulePlans(), base().expectedSubstantiveRules()), List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.SATISFIED)));
        assertEquals(AggregationStatus.CONFIGURATION_ERROR, result.status()); assertTrue(result.outcome().isEmpty());
    }
    @Test void approvedReleaseOutsideRequestedScopeIsConfigurationError() {
        var release = new AggregationContext.ReleasePin("release-1", "v1", true, "IN", "another-scope",
                Optional.of(DATE.minusYears(1)), Optional.of(DATE.plusYears(1)));
        var c = new AggregationContext(DATE, CUTOFF, "IN", "research-test-scope", "synthetic", "1", "norm-1", "aggregator-1",
                Optional.of(release), base().expectedSubstantiveRules(), base().rulePlans());
        var result = aggregator.aggregate(c, List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.SATISFIED)));
        assertEquals(AggregationStatus.CONFIGURATION_ERROR, result.status()); assertTrue(result.outcome().isEmpty());
    }
    @Test void missingEvidenceIsNeverInterpretedAsDisqualifier() {
        var c = base();
        assertOutcome(EligibilityOutcome.INSUFFICIENT_EVIDENCE, c, List.of(result(POSITIVE, EvaluationStatus.INSUFFICIENT_EVIDENCE), result(EXCLUSION, EvaluationStatus.SATISFIED)));
    }
    @Test void paymentFailureCannotEstablishEligibilityDisqualifier() {
        var plans = new LinkedHashMap<RuleId, AggregationContext.RulePlan>(); plans.put(POSITIVE, positivePlan()); plans.put(EXCLUSION, exclusionPlan());
        plans.put(ADMIN, new AggregationContext.RulePlan(RuleDimension.PAYMENT, Map.of(), false, false, false, Set.of(), Set.of()));
        var c = context(true, plans, Set.of(POSITIVE, EXCLUSION));
        var result = aggregator.aggregate(c, List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.SATISFIED), result(ADMIN, EvaluationStatus.NOT_SATISFIED)));
        assertEquals(Optional.of(EligibilityOutcome.ELIGIBLE), result.outcome());
    }
    @Test void emptyAssessmentCannotProduceEligibility() {
        var result = aggregator.aggregate(base(), List.of());
        assertEquals(AggregationStatus.NOT_ASSESSABLE, result.status()); assertTrue(result.outcome().isEmpty());
    }
    @Test void statusWithoutExplicitRuleMappingDoesNotBecomeAnOutcome() {
        var c = context(true, Map.of(POSITIVE, positivePlan(), EXCLUSION, exclusionPlan()), Set.of(POSITIVE, EXCLUSION));
        assertEquals(AggregationStatus.NOT_ASSESSABLE, aggregator.aggregate(c, List.of(result(POSITIVE, EvaluationStatus.NOT_APPLICABLE), result(EXCLUSION, EvaluationStatus.SATISFIED))).status());
    }
    @Test void explicitlyNotApplicableRuleDoesNotBlockPositiveCompletion() {
        var c = context(true, Map.of(POSITIVE, positivePlan(), EXCLUSION, new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE,
                Map.of(EvaluationStatus.NOT_APPLICABLE, RuleFindingKind.NOT_APPLICABLE), false, true, true, Set.of(), Set.of())), Set.of(POSITIVE, EXCLUSION));
        assertOutcome(EligibilityOutcome.ELIGIBLE, c, List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.NOT_APPLICABLE)));
    }
    @Test void sourceUnavailableHasInsufficientEvidencePrecedenceBeforeConditional() {
        var plans = Map.of(POSITIVE, positivePlan(Map.of(EvaluationStatus.SATISFIED, RuleFindingKind.OBJECTIVE_CONDITION_OUTSTANDING)),
                EXCLUSION, new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE, Map.of(EvaluationStatus.INSUFFICIENT_EVIDENCE, RuleFindingKind.SOURCE_UNAVAILABLE), false, true, true, Set.of(), Set.of()));
        assertOutcome(EligibilityOutcome.INSUFFICIENT_EVIDENCE, context(true, plans, Set.of(POSITIVE, EXCLUSION)), List.of(result(POSITIVE, EvaluationStatus.SATISFIED), result(EXCLUSION, EvaluationStatus.INSUFFICIENT_EVIDENCE)));
    }
    @Test void unrelatedMissingFactDoesNotEraseConfirmedDisqualifier() {
        var plans = Map.of(POSITIVE, positivePlan(Map.of(EvaluationStatus.INSUFFICIENT_EVIDENCE, RuleFindingKind.REQUIRED_FACT_MISSING)),
                EXCLUSION, exclusionPlan());
        assertOutcome(EligibilityOutcome.INELIGIBLE, context(true, plans, Set.of(POSITIVE, EXCLUSION)), List.of(result(POSITIVE, EvaluationStatus.INSUFFICIENT_EVIDENCE), result(EXCLUSION, EvaluationStatus.NOT_SATISFIED)));
    }

    private static void assertOutcome(EligibilityOutcome expected, AggregationContext c, List<EvaluationResult> input) {
        var result = new AssessmentAggregator().aggregate(c, input); assertEquals(AggregationStatus.FINAL, result.status()); assertEquals(Optional.of(expected), result.outcome());
    }
    private static AggregationContext base() { return context(true, Map.of(POSITIVE, positivePlan(), EXCLUSION, exclusionPlan()), Set.of(POSITIVE, EXCLUSION)); }
    private static AggregationContext context(boolean approved, Map<RuleId, AggregationContext.RulePlan> plans, Set<RuleId> expected) {
        return new AggregationContext(DATE, CUTOFF, "IN", "research-test-scope", "synthetic", "1", "norm-1", "aggregator-1",
                approved ? Optional.of(new AggregationContext.ReleasePin("release-1", "v1", true, "IN", "research-test-scope",
                        Optional.of(DATE.minusYears(1)), Optional.of(DATE.plusYears(1)))) : Optional.empty(), expected, plans);
    }
    private static AggregationContext.RulePlan positivePlan() { return positivePlan(Map.of(EvaluationStatus.SATISFIED, RuleFindingKind.REQUIREMENT_ESTABLISHED,
            EvaluationStatus.INSUFFICIENT_EVIDENCE, RuleFindingKind.REQUIRED_FACT_MISSING, EvaluationStatus.MANUAL_REVIEW_REQUIRED, RuleFindingKind.MATERIAL_CONFLICT)); }
    private static AggregationContext.RulePlan positivePlan(Map<EvaluationStatus, RuleFindingKind> map) {
        return new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE, map, true, false, true, Set.of(), Set.of());
    }
    private static AggregationContext.RulePlan exclusionPlan() {
        return new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE, Map.of(EvaluationStatus.SATISFIED, RuleFindingKind.NO_DISQUALIFIER_ESTABLISHED,
                EvaluationStatus.NOT_SATISFIED, RuleFindingKind.DISQUALIFIER_ESTABLISHED, EvaluationStatus.INSUFFICIENT_EVIDENCE, RuleFindingKind.REQUIRED_FACT_MISSING),
                false, true, true, Set.of(), Set.of());
    }
    private static EvaluationResult result(RuleId id, EvaluationStatus status) { return result(id, status, "TEST_REASON"); }
    private static EvaluationResult result(RuleId id, EvaluationStatus status, String reason) {
        return new EvaluationResult(id, Optional.of("release-1"), status, ApplicabilityDecision.applicable(), List.of(reason),
                "Synthetic test finding", List.of("fact-" + id.value()), List.of("evidence-" + id.value()), List.of(), List.of(),
                DATE, CUTOFF, "IN", "research-test-scope", "synthetic", "1", "norm-1", "v1", "rule-v1", List.of());
    }
    private static RuleId id(int number) { return new RuleId("PMK-MASTER-%03d".formatted(number)); }
}
