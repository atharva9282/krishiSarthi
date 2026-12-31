package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.aggregation.AggregationContext;
import com.krishisaarthi.backend.schemes.pmkisan.aggregation.AggregationResult;
import com.krishisaarthi.backend.schemes.pmkisan.aggregation.AggregationStatus;
import com.krishisaarthi.backend.schemes.pmkisan.aggregation.AssessmentAggregator;
import com.krishisaarthi.backend.schemes.pmkisan.aggregation.RuleFindingKind;
import com.krishisaarthi.backend.schemes.pmkisan.domain.DateWindow;
import com.krishisaarthi.backend.schemes.pmkisan.domain.EligibilityOutcome;
import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.AttributionAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.AttributionStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceAvailability;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceAvailabilityAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceCheckId;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceCheckStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceCheckType;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceDimension;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceObservation;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceObservationId;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceProvenance;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceSubjectReference;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ObservationContext;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ScopedEvidenceCheck;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.ApplicabilityDecision;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.AssessmentContext;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.EvaluationDecision;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.EvaluationResult;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.EvaluationStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactResolver;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.ResolvedFact;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.RuleEvaluator;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.RuleEvaluatorEngine;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.RuleEvaluatorRegistry;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.RuleEvaluation;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.RuleRelease;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.RuleReleaseRegistry;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.RuleSelection;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.RuleSelectionService;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleCatalogue;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDefinition;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDimension;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleGovernance;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizationCompatibilityTest {

    private static final Instant BASE = Instant.parse("2019-01-01T00:00:00Z");
    private static final Instant END = Instant.parse("2020-01-01T23:59:59Z");
    private static final Instant CUTOFF = Instant.parse("2019-02-01T23:59:59Z");
    private static final LocalDate AS_OF = LocalDate.of(2019, 2, 1);
    private static final String RELEASE_ID = "synthetic-release";
    private static final String APPROVAL = "synthetic-test-approval";
    private static final String EVALUATOR_ID = "synthetic-evaluator";
    private static final String EVALUATOR_VERSION = "test-v1";
    private static final String NORMALIZER_VERSION = "normalizer-v1";
    private static final String SCOPE = "scope";
    private static final FactKey LAND = FactKey.CULTIVABLE_LAND;
    private static final RuleId POSITIVE = new RuleId("PMK-MASTER-003");
    private static final RuleId EXCLUSION = new RuleId("PMK-MASTER-004");
    private static final RuleId PAYMENT = new RuleId("PMK-MASTER-073");

    private final RuleCatalogue catalogue = RuleCatalogue.load();
    private final RuleDefinition masterRule = activeRule();

    @Test
    void factResolverResolvesUnwrappedSubstantiveObservationAndPreservesProvenance() {
        NormalizedFactObservation normalized = normalizeLand();
        FactObservation fact = normalized.factObservation();

        assertEquals(LAND, fact.key());
        assertEquals(KnowledgeState.KNOWN, fact.knowledgeState());
        assertEquals("cultivable-land", fact.value().orElseThrow());
        assertEquals(FactObservation.ObservationDimension.SUBSTANTIVE, fact.dimension());
        assertEquals("subject-1", fact.factReference());
        assertEquals(NORMALIZER_VERSION, fact.normalizerVersion());
        assertEquals(Optional.of(LocalDate.of(2019, 1, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2020, 1, 1)), fact.validTo());
        assertEquals(Optional.of(SCOPE), fact.jurisdiction());
        assertEquals(List.of("source-obs-land"), fact.evidenceReferences());
        assertEquals(List.of("locator-obs-land"), fact.sourceReferences());

        ResolvedFact resolved = new FactResolver().resolve(LAND, context(Map.of(LAND, List.of(fact))));

        assertEquals(KnowledgeState.KNOWN, resolved.state());
        assertEquals(fact.value(), resolved.value());
        assertEquals(List.of(fact.factReference()), resolved.factReferences());
        assertEquals(fact.evidenceReferences(), resolved.evidenceReferences());
        assertEquals(fact.sourceReferences(), resolved.sourceReferences());
    }

    @Test
    void factResolverIgnoresNonSubstantiveNormalizedObservation() {
        NormalizedFactObservation normalized = normalizeAdministrative();
        FactObservation fact = normalized.factObservation();

        assertEquals(FactObservation.ObservationDimension.ADMINISTRATIVE, fact.dimension());
        assertNotEquals(FactObservation.ObservationDimension.SUBSTANTIVE, fact.dimension());
        assertFalse(normalizeAdministrativeResult().safeForFactResolution());

        ResolvedFact resolved = new FactResolver().resolve(LAND, context(Map.of(LAND, List.of(fact))));

        assertEquals(KnowledgeState.NOT_PROVIDED, resolved.state());
        assertTrue(resolved.value().isEmpty());
        assertTrue(resolved.factReferences().isEmpty());
        assertTrue(resolved.evidenceReferences().isEmpty());
        assertTrue(resolved.sourceReferences().isEmpty());
    }

    @Test
    void resolvedFactFlowsThroughRuleEvaluatorEngine() {
        NormalizedFactObservation normalized = normalizeLand();
        AtomicReference<ResolvedFact> captured = new AtomicReference<>();
        RuleDefinition definition = masterRule;
        RuleEvaluator evaluator = capturingEvaluator(definition.id().value(), captured);
        RuleEvaluatorEngine engine = engine(List.of(evaluator), Map.of(definition.id(), release(definition)));

        EvaluationResult result = engine.evaluate(new RuleSelection(List.of(definition.id())),
                context(Map.of(LAND, List.of(normalized.factObservation())))).getFirst();

        assertEquals(EvaluationStatus.SATISFIED, result.status());
        assertEquals(definition.id(), result.ruleId());
        assertEquals(Optional.of(RELEASE_ID), result.releaseReference());
        assertEquals("release-v1", result.releaseVersion());
        assertEquals(NORMALIZER_VERSION, result.normalizerVersion());
        assertEquals(EVALUATOR_ID, result.evaluatorId());
        assertEquals(EVALUATOR_VERSION, result.evaluatorVersion());
        assertEquals(AS_OF, result.assessmentDate());
        assertEquals(CUTOFF, result.observationCutoff());
        assertEquals(SCOPE, result.jurisdiction());
        assertEquals(SCOPE, result.assessmentScope());
        assertEquals(List.of(normalized.factObservation().factReference()), result.factReferences());
        assertEquals(normalized.factObservation().evidenceReferences(), result.evidenceReferences());
        assertEquals(definition.sourceReferences(), result.sourceReferences());

        ResolvedFact capturedFact = captured.get();
        assertNotNull(capturedFact);
        assertEquals(LAND, capturedFact.key());
        assertEquals(normalized.factObservation().value(), capturedFact.value());
        assertEquals(List.of(normalized.factObservation().factReference()), capturedFact.factReferences());
        assertEquals(normalized.factObservation().evidenceReferences(), capturedFact.evidenceReferences());
        assertEquals(normalized.factObservation().sourceReferences(), capturedFact.sourceReferences());
    }

    @Test
    void evaluationResultsFlowIntoAggregatorWithExistingPrecedence() {
        EvaluationResult positive = evaluatePositiveResult();
        EvaluationResult exclusion = evaluationResult(EXCLUSION, EvaluationStatus.SATISFIED, "EXCLUSION_MET");
        EvaluationResult payment = evaluationResult(PAYMENT, EvaluationStatus.NOT_SATISFIED, "PAYMENT_FAILURE");

        AggregationResult aggregated = new AssessmentAggregator()
                .aggregate(aggregationContext(), List.of(exclusion, payment, positive));

        assertEquals(AggregationStatus.FINAL, aggregated.status());
        assertEquals(Optional.of(EligibilityOutcome.ELIGIBLE), aggregated.outcome());
        assertTrue(aggregated.ruleEvaluations().contains(positive));
        assertTrue(aggregated.nonSubstantiveObservations().contains(payment));
        assertEquals(2, aggregated.contributingRuleIds().size());
    }

    @Test
    void insufficientEvidenceAndNonSubstantiveFailureDoNotCreateIneligibility() {
        EvaluationResult positiveInsufficient = evaluationResult(POSITIVE,
                EvaluationStatus.INSUFFICIENT_EVIDENCE, "MATERIAL_FACT_UNRESOLVED");
        EvaluationResult exclusion = evaluationResult(EXCLUSION, EvaluationStatus.SATISFIED, "EXCLUSION_MET");
        EvaluationResult payment = evaluationResult(PAYMENT, EvaluationStatus.NOT_SATISFIED, "PAYMENT_FAILURE");

        AggregationResult aggregated = new AssessmentAggregator()
                .aggregate(aggregationContext(), List.of(positiveInsufficient, exclusion, payment));

        assertEquals(AggregationStatus.FINAL, aggregated.status());
        assertEquals(Optional.of(EligibilityOutcome.INSUFFICIENT_EVIDENCE), aggregated.outcome());
        assertNotEquals(Optional.of(EligibilityOutcome.INELIGIBLE), aggregated.outcome());
        assertTrue(aggregated.nonSubstantiveObservations().contains(payment));
    }

    @Test
    void normalizationBoundaryProducesOnlyObservationsAndMetadata() {
        NormalizationResult normalization = normalizeLandResult();
        assertEquals(NormalizationStatus.SUCCESS, normalization.status());
        assertEquals(1, normalization.normalizedObservations().size());
        assertTrue(normalization.safeForFactResolution());
        NormalizedFactObservation normalized = normalization.normalizedObservations().get(0);

        ResolvedFact resolved = new FactResolver()
                .resolve(LAND, context(Map.of(LAND, List.of(normalized.factObservation()))));
        assertEquals(KnowledgeState.KNOWN, resolved.state());

        EvaluationResult positive = evaluatePositiveResult(normalized);
        assertEquals(EvaluationStatus.SATISFIED, positive.status());
        assertEquals(List.of(normalized.factObservation().factReference()), positive.factReferences());

        AggregationResult aggregated = new AssessmentAggregator().aggregate(aggregationContext(),
                List.of(evaluationResult(EXCLUSION, EvaluationStatus.SATISFIED, "EXCLUSION_MET"),
                        evaluationResult(PAYMENT, EvaluationStatus.NOT_SATISFIED, "PAYMENT_FAILURE"),
                        positive));
        assertEquals(AggregationStatus.FINAL, aggregated.status());
        assertEquals(Optional.of(EligibilityOutcome.ELIGIBLE), aggregated.outcome());
        assertEquals(NormalizationResult.class, normalization.getClass());
        assertEquals(EvaluationResult.class, positive.getClass());
        assertEquals(AggregationResult.class, aggregated.getClass());
    }

    private NormalizationResult normalizeLandResult() {
        return normalize(List.of(substantiveLandObservation()), substantiveMapping());
    }

    private NormalizedFactObservation normalizeLand() {
        return normalizeLandResult().normalizedObservations().get(0);
    }

    private NormalizationResult normalizeAdministrativeResult() {
        return normalize(List.of(administrativeObservation()), administrativeMapping());
    }

    private NormalizedFactObservation normalizeAdministrative() {
        return normalizeAdministrativeResult().normalizedObservations().get(0);
    }

    private EvaluationResult evaluatePositiveResult() {
        return evaluatePositiveResult(normalizeLand());
    }

    private EvaluationResult evaluatePositiveResult(NormalizedFactObservation normalized) {
        RuleDefinition definition = masterRule;
        RuleEvaluator evaluator = new RuleEvaluator() {
            public String ruleId() {
                return definition.id().value();
            }

            public String evaluatorId() {
                return EVALUATOR_ID;
            }

            public String implementationVersion() {
                return EVALUATOR_VERSION;
            }

            public Set<FactKey> requiredFacts() {
                return Set.of(LAND);
            }

            public EvaluationDecision evaluate(RuleEvaluation request) {
                return new EvaluationDecision(EvaluationStatus.SATISFIED, List.of("ENGINE_SATISFIED"),
                        "Synthetic engine decision.", List.of());
            }
        };
        RuleEvaluatorEngine engine = engine(List.of(evaluator), Map.of(definition.id(), release(definition)));
        return engine.evaluate(new RuleSelection(List.of(definition.id())),
                context(Map.of(LAND, List.of(normalized.factObservation())))).getFirst();
    }

    private RuleEvaluator capturingEvaluator(String ruleId, AtomicReference<ResolvedFact> captured) {
        return new RuleEvaluator() {
            public String ruleId() {
                return ruleId;
            }

            public String evaluatorId() {
                return EVALUATOR_ID;
            }

            public String implementationVersion() {
                return EVALUATOR_VERSION;
            }

            public Set<FactKey> requiredFacts() {
                return Set.of(LAND);
            }

            public EvaluationDecision evaluate(RuleEvaluation request) {
                captured.set(request.fact(LAND));
                return new EvaluationDecision(EvaluationStatus.SATISFIED, List.of("ENGINE_SATISFIED"),
                        "Synthetic engine decision.", List.of());
            }
        };
    }

    private RuleEvaluatorEngine engine(List<RuleEvaluator> evaluators, Map<RuleId, RuleRelease> releases) {
        return new RuleEvaluatorEngine(new RuleSelectionService(catalogue), new RuleReleaseRegistry(releases),
                new RuleEvaluatorRegistry(evaluators), new FactResolver());
    }

    private RuleDefinition activeRule() {
        RuleDefinition base = catalogue.find(new RuleId("PMK-MASTER-003")).orElseThrow();
        RuleGovernance governance = new RuleGovernance(
                RuleGovernance.Lifecycle.ACTIVE,
                true,
                Optional.of(new RuleGovernance.ApprovedRelease(RELEASE_ID, APPROVAL,
                        Instant.parse("2019-01-01T00:00:00Z"))),
                new RuleGovernance.Applicability(true, Set.of(SCOPE),
                        new DateWindow(Optional.of(LocalDate.of(2018, 1, 1)),
                                Optional.of(LocalDate.of(2020, 1, 1))),
                        List.of("synthetic-source")),
                new RuleGovernance.Dependencies(true, Set.of(), Set.of()),
                List.of());
        return new RuleDefinition(base.id(), base.originalId(), base.title(), base.category(), RuleDimension.SUBSTANTIVE,
                base.inputConcepts(), base.sources(), base.sourceLocator(), base.provision(), base.applicability(),
                base.researchNotes(), base.definitionVersion(), governance, base.sourceReferences());
    }

    private RuleRelease release(RuleDefinition definition) {
        return new RuleRelease(definition.id(), definition, RELEASE_ID, "release-v1",
                RuleRelease.Lifecycle.ACTIVE, true, APPROVAL, AS_OF,
                Optional.of(LocalDate.of(2018, 1, 1)), Optional.of(LocalDate.of(2020, 1, 1)),
                List.of(), List.of(), Set.of(LAND), EVALUATOR_ID, EVALUATOR_VERSION,
                definition.definitionVersion(), ignored -> ApplicabilityDecision.applicable());
    }

    private AssessmentContext context(Map<FactKey, List<FactObservation>> observations) {
        return new AssessmentContext("assessment-1", AS_OF, CUTOFF, SCOPE, SCOPE, EVALUATOR_ID,
                EVALUATOR_VERSION, NORMALIZER_VERSION, observations);
    }

    private AggregationContext aggregationContext() {
        Map<RuleId, AggregationContext.RulePlan> plans = new LinkedHashMap<>();
        plans.put(POSITIVE, positivePlan());
        plans.put(EXCLUSION, exclusionPlan());
        plans.put(PAYMENT, paymentPlan());
        return new AggregationContext(AS_OF, CUTOFF, SCOPE, SCOPE, EVALUATOR_ID, EVALUATOR_VERSION,
                NORMALIZER_VERSION, "aggregator-1",
                Optional.of(new AggregationContext.ReleasePin(RELEASE_ID, "release-v1", true, SCOPE, SCOPE,
                        Optional.of(LocalDate.of(2018, 1, 1)), Optional.of(LocalDate.of(2020, 1, 1)))),
                Set.of(POSITIVE, EXCLUSION), plans);
    }

    private static AggregationContext.RulePlan positivePlan() {
        return new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE,
                Map.of(EvaluationStatus.SATISFIED, RuleFindingKind.REQUIREMENT_ESTABLISHED,
                        EvaluationStatus.INSUFFICIENT_EVIDENCE, RuleFindingKind.REQUIRED_FACT_MISSING,
                        EvaluationStatus.MANUAL_REVIEW_REQUIRED, RuleFindingKind.MATERIAL_CONFLICT),
                true, false, true, Set.of(), Set.of());
    }

    private static AggregationContext.RulePlan exclusionPlan() {
        return new AggregationContext.RulePlan(RuleDimension.SUBSTANTIVE,
                Map.of(EvaluationStatus.SATISFIED, RuleFindingKind.NO_DISQUALIFIER_ESTABLISHED,
                        EvaluationStatus.NOT_SATISFIED, RuleFindingKind.DISQUALIFIER_ESTABLISHED,
                        EvaluationStatus.INSUFFICIENT_EVIDENCE, RuleFindingKind.REQUIRED_FACT_MISSING),
                false, true, true, Set.of(), Set.of());
    }

    private static AggregationContext.RulePlan paymentPlan() {
        return new AggregationContext.RulePlan(RuleDimension.PAYMENT, Map.of(), false, false, false,
                Set.of(), Set.of());
    }

    private static EvaluationResult evaluationResult(RuleId id, EvaluationStatus status, String reason) {
        return new EvaluationResult(id, Optional.of(RELEASE_ID), status, ApplicabilityDecision.applicable(),
                List.of(reason), "Synthetic aggregation finding", List.of("fact-" + id.value()),
                List.of("evidence-" + id.value()), List.of(), List.of(), AS_OF, CUTOFF, SCOPE, SCOPE,
                EVALUATOR_ID, EVALUATOR_VERSION, NORMALIZER_VERSION, "release-v1", "rule-v1", List.of());
    }

    private static EvidenceToFactMapping substantiveMapping() {
        return mapping("mapping-substantive", LAND, Set.of(EvidenceDimension.SUBSTANTIVE),
                FactObservation.ObservationDimension.SUBSTANTIVE, false);
    }

    private static EvidenceToFactMapping administrativeMapping() {
        return mapping("mapping-admin", LAND, Set.of(EvidenceDimension.ADMINISTRATIVE),
                FactObservation.ObservationDimension.ADMINISTRATIVE, false);
    }

    private static EvidenceToFactMapping mapping(
            String mappingId,
            FactKey factKey,
            Set<EvidenceDimension> allowedDimensions,
            FactObservation.ObservationDimension outputDimension,
            boolean requiresProvenanceComplete) {
        return new EvidenceToFactMapping(
                mappingId,
                "mapping-v1",
                "land-route",
                Set.of("check-1"),
                EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                allowedDimensions,
                false,
                requiresProvenanceComplete,
                null,
                false,
                Optional.empty(),
                false,
                false,
                factKey,
                outputDimension,
                (observation, mappedMapping, ctx) -> new EvidenceToFactMapping.ConvertedFact(
                        KnowledgeState.KNOWN,
                        Optional.of(observation.claimOrFactConcept())),
                SCOPE,
                LocalDate.of(2018, 1, 1),
                LocalDate.of(2020, 1, 1),
                MappingLifecycle.ACTIVE,
                "approval-1",
                LocalDate.of(2019, 1, 1),
                new MappingRelease("release-1", "release-v1"),
                true,
                Optional.empty(),
                Optional.empty());
    }

    private static EvidenceObservation substantiveLandObservation() {
        return observation("obs-land", "cultivable-land", EvidenceDimension.SUBSTANTIVE,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);
    }

    private static EvidenceObservation administrativeObservation() {
        return observation("obs-admin", "administrative-record", EvidenceDimension.ADMINISTRATIVE,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);
    }

    private static EvidenceObservation observation(
            String id,
            String claim,
            EvidenceDimension dimension,
            EvidenceCheckStatus checkStatus) {
        return new EvidenceObservation(
                new EvidenceObservationId(id),
                new EvidenceSubjectReference("subject-1"),
                new VersionReference("evidence", "v1"),
                claim,
                dimension,
                ObservationContext.notSupplied(),
                new EvidenceAvailabilityAssessment(
                        EvidenceAvailability.RECEIVED,
                        Optional.of(new VersionReference("evidence", "v1")),
                        Optional.empty(),
                        BASE,
                        Optional.empty()),
                new AttributionAssessment(
                        AttributionStatus.NOT_ASSESSED,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty()),
                List.of(new ScopedEvidenceCheck(
                        new EvidenceCheckId("check-1"),
                        EvidenceCheckType.SOURCE_ATTRIBUTION,
                        checkStatus,
                        new EvidenceSubjectReference("subject-1"),
                        SCOPE,
                        BASE,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        List.of(new VersionReference("source-" + id, "v1")))),
                List.of(),
                new EvidenceProvenance(
                        Optional.empty(),
                        Optional.of(BASE),
                        Optional.of(BASE),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of("locator-" + id),
                        Optional.empty(),
                        Optional.empty()),
                ProvenanceAssessment.notAssessed(),
                BASE,
                Optional.of(BASE),
                Optional.of(END),
                List.of());
    }

    private static NormalizationContext context() {
        return new NormalizationContext(AS_OF, CUTOFF, SCOPE, SCOPE, NORMALIZER_VERSION,
                Optional.empty(), Optional.empty(), Optional.of("assessment-1"));
    }

    private static NormalizationResult normalize(
            List<EvidenceObservation> observations,
            EvidenceToFactMapping mapping) {
        return new EvidenceToFactNormalizer()
                .normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                        observations,
                        Set.of(mapping.outputFactKey()),
                        context(),
                        List.of(mapping)))
                .get(0);
    }
}
