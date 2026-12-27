package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DateWindow;
import com.krishisaarthi.backend.schemes.pmkisan.domain.FactContext;
import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleCatalogue;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDefinition;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDimension;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleGovernance;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RuleEvaluatorEngineTest {
    private static final String RELEASE_ID = "synthetic-release";
    private static final String APPROVAL = "synthetic-test-approval";
    private static final String EVALUATOR_ID = "synthetic-evaluator";
    private static final String EVALUATOR_VERSION = "test-v1";
    private static final Instant CUTOFF = Instant.parse("2019-02-01T23:59:59Z");
    private static final LocalDate AS_OF = LocalDate.of(2019, 2, 1);

    private final RuleCatalogue catalogue = RuleCatalogue.load();
    private final RuleDefinition base = catalogue.find(new RuleId("PMK-MASTER-003")).orElseThrow();

    @Test
    void allCanonicalRulesStayBlockedWithoutGovernedRelease() {
        var engine = engine(List.of(), Map.of());
        var results = engine.evaluate(new RuleSelection(catalogue.all().stream().map(RuleDefinition::id).toList()), context(Map.of()));
        assertEquals(84, results.size());
        assertTrue(results.stream().allMatch(r -> r.status() == EvaluationStatus.BLOCKED));
        assertTrue(results.stream().allMatch(r -> r.reasonCodes().contains("NO_APPROVED_RELEASE")));
        assertTrue(results.stream().allMatch(r -> r.evidenceReferences().isEmpty()));
        assertTrue(catalogue.all().stream().allMatch(r -> r.governance().lifecycle()
                == com.krishisaarthi.backend.schemes.pmkisan.rules.RuleGovernance.Lifecycle.DRAFT));
        assertTrue(catalogue.all().stream().noneMatch(r -> r.governance().executable()));
    }

    @Test
    void evaluatorRunsExactlyOnceAndResultsAreStableAndTraceable() {
        AtomicInteger calls = new AtomicInteger();
        RuleEvaluator evaluator = evaluator("PMK-MASTER-003", EvaluationStatus.SATISFIED, calls, "stable result");
        var definition = active(base, RuleDimension.SUBSTANTIVE);
        var engine = engine(List.of(evaluator), Map.of(definition.id(), release(definition)));
        var onlyDeclaredFact = Map.of(FactKey.CULTIVABLE_LAND,
                List.of(observation(FactKey.CULTIVABLE_LAND, KnowledgeState.KNOWN, true, "cultivable")));
        var ctx = context(onlyDeclaredFact);
        var first = engine.evaluate(new RuleSelection(List.of(definition.id())), ctx).getFirst();
        var second = engine.evaluate(new RuleSelection(List.of(definition.id())), ctx).getFirst();
        assertEquals(2, calls.get(), first.reasonCodes() + " / " + first.explanation());
        assertEquals(first, second);
        assertEquals(EvaluationStatus.SATISFIED, first.status());
        assertEquals(definition.sourceReferences(), first.sourceReferences());
        assertEquals(1, first.factReferences().size());
        assertEquals(1, first.evidenceReferences().size());
    }

    @Test
    void knownFalseIsPassedAsFalseAndCanProduceNotSatisfied() {
        AtomicInteger calls = new AtomicInteger();
        RuleEvaluator evaluator = new RuleEvaluator() {
            public String ruleId() { return "PMK-MASTER-003"; }
            public String evaluatorId() { return EVALUATOR_ID; }
            public String implementationVersion() { return EVALUATOR_VERSION; }
            public Set<FactKey> requiredFacts() { return Set.of(FactKey.CULTIVABLE_LAND); }
            public EvaluationDecision evaluate(RuleEvaluation input) {
                calls.incrementAndGet();
                assertEquals(Boolean.FALSE, input.fact(FactKey.CULTIVABLE_LAND).value().orElseThrow());
                return decision(EvaluationStatus.NOT_SATISFIED, "DEFINED_NEGATIVE");
            }
        };
        var definition = active(base, RuleDimension.SUBSTANTIVE);
        Map<FactKey, List<FactObservation>> facts = knownFacts(definition,
                Map.of(FactKey.CULTIVABLE_LAND, Boolean.FALSE));
        var result = engine(List.of(evaluator), Map.of(definition.id(), release(definition)))
                .evaluate(new RuleSelection(List.of(definition.id())), context(facts)).getFirst();
        assertEquals(EvaluationStatus.NOT_SATISFIED, result.status());
        assertEquals(1, calls.get());
    }

    @Test
    void unknownUnverifiedStaleFutureAndUnknownValidityNeverBecomeFalse() {
        var resolver = new FactResolver();
        var unknown = context(Map.of());
        assertEquals(KnowledgeState.NOT_PROVIDED, resolver.resolve(FactKey.CULTIVABLE_LAND, unknown).state());
        var unverified = new FactObservation(FactKey.CULTIVABLE_LAND, KnowledgeState.KNOWN, Optional.of(true),
                Optional.empty(), "unverified", List.of("e1"), List.of("s1"),
                Instant.parse("2019-01-01T00:00:00Z"), "normalizer-v1", Optional.of(LocalDate.of(2018, 1, 1)),
                Optional.of(LocalDate.of(2020, 1, 1)), Optional.of("scope"),
                FactObservation.ObservationDimension.SUBSTANTIVE);
        assertEquals(KnowledgeState.UNAVAILABLE,
                resolver.resolve(FactKey.CULTIVABLE_LAND, context(Map.of(FactKey.CULTIVABLE_LAND, List.of(unverified)))).state());
        var expired = observation(FactKey.CULTIVABLE_LAND, KnowledgeState.KNOWN, false, "expired", "e2", "s2",
                Instant.parse("2018-01-01T00:00:00Z"), Optional.of(LocalDate.of(2017, 1, 1)), Optional.of(LocalDate.of(2018, 12, 31)), Optional.of("scope"));
        var expiredResult = resolver.resolve(FactKey.CULTIVABLE_LAND,
                context(Map.of(FactKey.CULTIVABLE_LAND, List.of(expired))));
        assertEquals(KnowledgeState.STALE, expiredResult.state());
        assertTrue(expiredResult.evidenceReferences().isEmpty());
        var future = observation(FactKey.CULTIVABLE_LAND, KnowledgeState.KNOWN, false, "future", "future-evidence", "future-source",
                CUTOFF.plusSeconds(1), Optional.of(LocalDate.of(2018, 1, 1)), Optional.of(LocalDate.of(2020, 1, 1)), Optional.of("scope"));
        var futureResult = resolver.resolve(FactKey.CULTIVABLE_LAND,
                context(Map.of(FactKey.CULTIVABLE_LAND, List.of(future))));
        assertEquals(KnowledgeState.NOT_PROVIDED, futureResult.state());
        assertTrue(futureResult.evidenceReferences().isEmpty());
        var unbounded = observation(FactKey.CULTIVABLE_LAND, KnowledgeState.KNOWN, false, "unbounded", "e3", "s3",
                Instant.parse("2019-01-01T00:00:00Z"), Optional.empty(), Optional.of(LocalDate.of(2020, 1, 1)), Optional.of("scope"));
        assertEquals(KnowledgeState.INCOMPLETE,
                resolver.resolve(FactKey.CULTIVABLE_LAND, context(Map.of(FactKey.CULTIVABLE_LAND, List.of(unbounded)))).state());
        var wrongJurisdiction = observation(FactKey.CULTIVABLE_LAND, KnowledgeState.KNOWN, false, "other", "e4", "s4",
                Instant.parse("2019-01-01T00:00:00Z"), Optional.of(LocalDate.of(2018, 1, 1)),
                Optional.of(LocalDate.of(2020, 1, 1)), Optional.of("another-scope"));
        assertEquals(KnowledgeState.UNAVAILABLE, resolver.resolve(FactKey.CULTIVABLE_LAND,
                context(Map.of(FactKey.CULTIVABLE_LAND, List.of(wrongJurisdiction)))).state());
        var wrongNormalizer = observation(FactKey.CULTIVABLE_LAND, KnowledgeState.KNOWN, false, "other-normalizer", "e5", "s5",
                Instant.parse("2019-01-01T00:00:00Z"), Optional.of(LocalDate.of(2018, 1, 1)),
                Optional.of(LocalDate.of(2020, 1, 1)), Optional.of("scope"));
        var wrongVersion = new FactObservation(wrongNormalizer.key(), wrongNormalizer.knowledgeState(), wrongNormalizer.value(),
                wrongNormalizer.verification(), wrongNormalizer.factReference(), wrongNormalizer.evidenceReferences(),
                wrongNormalizer.sourceReferences(), wrongNormalizer.observedAt(), "different-normalizer",
                wrongNormalizer.validFrom(), wrongNormalizer.validTo(), wrongNormalizer.jurisdiction(), wrongNormalizer.dimension());
        assertEquals(KnowledgeState.UNAVAILABLE, resolver.resolve(FactKey.CULTIVABLE_LAND,
                context(Map.of(FactKey.CULTIVABLE_LAND, List.of(wrongVersion)))).state());
        var boundary = observation(FactKey.CULTIVABLE_LAND, KnowledgeState.KNOWN, true, "boundary", "eb", "sb",
                CUTOFF, Optional.of(AS_OF), Optional.of(AS_OF), Optional.of("scope"));
        assertEquals(KnowledgeState.KNOWN, resolver.resolve(FactKey.CULTIVABLE_LAND,
                context(Map.of(FactKey.CULTIVABLE_LAND, List.of(boundary)))).state());
    }

    @Test
    void conflictingAndDifferentlyValuedObservationsRequireReview() {
        var a = observation(FactKey.CULTIVABLE_LAND, KnowledgeState.KNOWN, false, "a");
        var b = observation(FactKey.CULTIVABLE_LAND, KnowledgeState.KNOWN, true, "b");
        var resolved = new FactResolver().resolve(FactKey.CULTIVABLE_LAND,
                context(Map.of(FactKey.CULTIVABLE_LAND, List.of(b, a))));
        assertEquals(KnowledgeState.CONFLICTING, resolved.state());
        assertEquals(List.of("a", "b"), resolved.conflictReferences());
        assertEquals(List.of("evidence-a", "evidence-b"), resolved.evidenceReferences());
        assertEquals(List.of("source-a", "source-b"), resolved.sourceReferences());
        var definition = active(base, RuleDimension.SUBSTANTIVE);
        var counted = new AtomicInteger();
        var result = eval(engine(List.of(evaluator(definition.id().value(), EvaluationStatus.SATISFIED, counted, "synthetic")),
                Map.of(definition.id(), release(definition))), definition,
                context(Map.of(FactKey.CULTIVABLE_LAND, List.of(b, a))));
        assertEquals(EvaluationStatus.MANUAL_REVIEW_REQUIRED, result.status());
        assertEquals(0, counted.get());
    }

    @Test
    void governanceApplicabilityAndEvaluatorContractsFailClosed() {
        var definition = active(base, RuleDimension.SUBSTANTIVE);
        var noApproval = engine(List.of(evaluator(definition.id().value(), EvaluationStatus.SATISFIED, new AtomicInteger(), "x")), Map.of());
        assertEquals(EvaluationStatus.BLOCKED, eval(noApproval, definition, context(knownFacts(definition, Map.of()))).status());
        assertThrows(IllegalArgumentException.class, () -> new RuleRelease(definition.id(), definition, RELEASE_ID, "v1",
                RuleRelease.Lifecycle.ACTIVE, false, "", AS_OF, Optional.empty(), Optional.empty(), List.of(), List.of(),
                Set.of(FactKey.CULTIVABLE_LAND), EVALUATOR_ID, EVALUATOR_VERSION, definition.definitionVersion(),
                ignored -> ApplicabilityDecision.applicable()));

        var noEvaluator = engine(List.of(), Map.of(definition.id(), release(definition)));
        assertEquals(EvaluationStatus.NOT_EXECUTABLE, eval(noEvaluator, definition, context(knownFacts(definition, Map.of()))).status());

        var draftDefinition = base;
        assertEquals(EvaluationStatus.BLOCKED, eval(engine(List.of(evaluator(base.id().value(), EvaluationStatus.SATISFIED, new AtomicInteger(), "x")),
                Map.of(base.id(), release(draftDefinition))), draftDefinition, context(Map.of())).status());

        var unresolvedRelease = release(definition, ApplicabilityDecision.unresolved("UNKNOWN_SCOPE", "Scope not established"));
        var reviewEngine = engine(List.of(evaluator(definition.id().value(), EvaluationStatus.SATISFIED, new AtomicInteger(), "x")),
                Map.of(definition.id(), unresolvedRelease));
        assertEquals(EvaluationStatus.MANUAL_REVIEW_REQUIRED,
                eval(reviewEngine, definition, context(knownFacts(definition, Map.of()))).status());

        var notApplicable = release(definition, new ApplicabilityDecision(ApplicabilityStatus.NOT_APPLICABLE,
                List.of("OUT_OF_SCOPE"), "Outside tested scope"));
        assertEquals(EvaluationStatus.NOT_APPLICABLE, eval(engine(List.of(), Map.of(definition.id(), notApplicable)),
                definition, context(Map.of())).status());

        var mismatched = release(definition, ApplicabilityDecision.applicable(), "different-release");
        assertTrue(eval(engine(List.of(), Map.of(definition.id(), mismatched)), definition, context(Map.of()))
                .reasonCodes().contains("RELEASE_IDENTITY_MISMATCH"));

        var wrongVersion = new RuleEvaluator() {
            public String ruleId() { return definition.id().value(); }
            public String evaluatorId() { return EVALUATOR_ID; }
            public String implementationVersion() { return "wrong"; }
            public Set<FactKey> requiredFacts() { return Set.of(FactKey.CULTIVABLE_LAND); }
            public EvaluationDecision evaluate(RuleEvaluation request) { throw new AssertionError("must not run"); }
        };
        assertTrue(eval(engine(List.of(wrongVersion), Map.of(definition.id(), release(definition))), definition,
                context(knownFacts(definition, Map.of()))).reasonCodes().contains("EVALUATOR_CONTRACT_MISMATCH"));

        var draftRelease = release(definition, ApplicabilityDecision.applicable(), RuleRelease.Lifecycle.DRAFT, true, APPROVAL);
        assertTrue(eval(engine(List.of(), Map.of(definition.id(), draftRelease)), definition, context(Map.of()))
                .reasonCodes().contains("RELEASE_NOT_EXECUTABLE"));
        var disabledRelease = release(definition, ApplicabilityDecision.applicable(), RuleRelease.Lifecycle.APPROVED, false, APPROVAL);
        assertTrue(eval(engine(List.of(), Map.of(definition.id(), disabledRelease)), definition, context(Map.of()))
                .reasonCodes().contains("RELEASE_NOT_EXECUTABLE"));
        var missingApproval = release(definition, ApplicabilityDecision.applicable(), RuleRelease.Lifecycle.APPROVED, true, "");
        assertEquals(EvaluationStatus.BLOCKED,
                eval(engine(List.of(), Map.of(definition.id(), missingApproval)), definition, context(Map.of())).status());
    }

    @Test
    void paymentAdministrativeAndTechnicalRulesCannotEvaluateAsEligibility() {
        var paymentRule = catalogue.find(new RuleId("PMK-MASTER-073")).orElseThrow();
        var definition = active(paymentRule, RuleDimension.TECHNICAL);
        var result = eval(engine(List.of(), Map.of(definition.id(), release(definition))), definition, context(Map.of()));
        assertEquals(EvaluationStatus.NOT_EXECUTABLE, result.status());
        assertTrue(result.reasonCodes().contains("NON_SUBSTANTIVE_DIMENSION"));
    }

    @Test
    void releaseRequiresKnownEffectivePeriodAndCannotBeUsedBeforeApproval() {
        var definition = active(base, RuleDimension.SUBSTANTIVE);
        var calls = new AtomicInteger();
        var evaluator = evaluator(definition.id().value(), EvaluationStatus.SATISFIED, calls, "synthetic");
        var missingPeriod = new RuleRelease(definition.id(), definition, RELEASE_ID, "release-v1",
                RuleRelease.Lifecycle.ACTIVE, true, APPROVAL, AS_OF, Optional.empty(), Optional.empty(),
                List.of(), List.of(), Set.of(FactKey.CULTIVABLE_LAND), EVALUATOR_ID, EVALUATOR_VERSION,
                definition.definitionVersion(), ignored -> ApplicabilityDecision.applicable());
        var missingPeriodResult = eval(engine(List.of(evaluator), Map.of(definition.id(), missingPeriod)),
                definition, context(knownFacts(definition, Map.of())));
        assertEquals(EvaluationStatus.BLOCKED, missingPeriodResult.status());
        assertTrue(missingPeriodResult.reasonCodes().contains("RELEASE_PERIOD_UNRESOLVED"));

        var futureApproval = new RuleRelease(definition.id(), definition, RELEASE_ID, "release-v1",
                RuleRelease.Lifecycle.ACTIVE, true, APPROVAL, AS_OF.plusDays(1),
                Optional.of(LocalDate.of(2018, 1, 1)), Optional.of(LocalDate.of(2020, 1, 1)),
                List.of(), List.of(), Set.of(FactKey.CULTIVABLE_LAND), EVALUATOR_ID, EVALUATOR_VERSION,
                definition.definitionVersion(), ignored -> ApplicabilityDecision.applicable());
        var futureApprovalResult = eval(engine(List.of(evaluator), Map.of(definition.id(), futureApproval)),
                definition, context(knownFacts(definition, Map.of())));
        assertEquals(EvaluationStatus.BLOCKED, futureApprovalResult.status());
        assertTrue(futureApprovalResult.reasonCodes().contains("RELEASE_NOT_YET_APPROVED"));
        assertEquals(0, calls.get());
    }
    @Test
    void evaluatorFailureIsExplicitAndDoesNotBecomeAConclusion() {
        var definition = active(base, RuleDimension.SUBSTANTIVE);
        var broken = new RuleEvaluator() {
            public String ruleId() { return definition.id().value(); }
            public String evaluatorId() { return EVALUATOR_ID; }
            public String implementationVersion() { return EVALUATOR_VERSION; }
            public Set<FactKey> requiredFacts() { return Set.of(FactKey.CULTIVABLE_LAND); }
            public EvaluationDecision evaluate(RuleEvaluation request) { throw new IllegalStateException("synthetic defect"); }
        };
        var result = eval(engine(List.of(broken), Map.of(definition.id(), release(definition))), definition,
                context(knownFacts(definition, Map.of())));
        assertEquals(EvaluationStatus.BLOCKED, result.status());
        assertTrue(result.reasonCodes().contains("EVALUATOR_FAILURE"));
        assertFalse(result.status() == EvaluationStatus.SATISFIED || result.status() == EvaluationStatus.NOT_SATISFIED);
    }

    @Test
    void missingDeclaredFactReturnsInsufficientEvidenceWithoutCallingEvaluator() {
        var definition = active(base, RuleDimension.SUBSTANTIVE);
        var calls = new AtomicInteger();
        var evaluator = evaluator(definition.id().value(), EvaluationStatus.SATISFIED, calls, "must not run");
        var result = eval(engine(List.of(evaluator), Map.of(definition.id(), release(definition))), definition, context(Map.of()));
        assertEquals(EvaluationStatus.INSUFFICIENT_EVIDENCE, result.status());
        assertEquals(0, calls.get());
        assertTrue(result.evidenceReferences().isEmpty());
        assertNotEquals(EvaluationStatus.SATISFIED, result.status());
        assertNotEquals(EvaluationStatus.NOT_SATISFIED, result.status());
    }

    private EvaluationResult eval(RuleEvaluatorEngine engine, RuleDefinition definition, AssessmentContext context) {
        return engine.evaluate(new RuleSelection(List.of(definition.id())), context).getFirst();
    }
    private RuleEvaluatorEngine engine(List<RuleEvaluator> evaluators, Map<RuleId, RuleRelease> releases) {
        return new RuleEvaluatorEngine(new RuleSelectionService(catalogue), new RuleReleaseRegistry(releases),
                new RuleEvaluatorRegistry(evaluators), new FactResolver());
    }
    private RuleEvaluator evaluator(String id, EvaluationStatus status, AtomicInteger calls, String explanation) {
        return new RuleEvaluator() {
            public String ruleId() { return id; }
            public String evaluatorId() { return EVALUATOR_ID; }
            public String implementationVersion() { return EVALUATOR_VERSION; }
            public Set<FactKey> requiredFacts() { return Set.of(FactKey.CULTIVABLE_LAND); }
            public EvaluationDecision evaluate(RuleEvaluation request) { calls.incrementAndGet(); return decision(status, explanation); }
        };
    }
    private EvaluationDecision decision(EvaluationStatus status, String reason) {
        return new EvaluationDecision(status, List.of(reason), "Synthetic test decision.", List.of());
    }
    private RuleDefinition active(RuleDefinition original, RuleDimension dimension) {
        var governance = new RuleGovernance(RuleGovernance.Lifecycle.ACTIVE, true,
                Optional.of(new RuleGovernance.ApprovedRelease(RELEASE_ID, APPROVAL, Instant.parse("2019-01-01T00:00:00Z"))),
                new RuleGovernance.Applicability(true, Set.of("scope"),
                        new DateWindow(Optional.of(LocalDate.of(2018, 1, 1)), Optional.of(LocalDate.of(2020, 1, 1))), List.of("synthetic-source")),
                new RuleGovernance.Dependencies(true, Set.of(), Set.of()), List.of());
        return new RuleDefinition(original.id(), original.originalId(), original.title(), original.category(), dimension,
                original.inputConcepts(), original.sources(), original.sourceLocator(), original.provision(),
                original.applicability(), original.researchNotes(), original.definitionVersion(), governance,
                original.sourceReferences());
    }
    private RuleRelease release(RuleDefinition definition) { return release(definition, ApplicabilityDecision.applicable()); }
    private RuleRelease release(RuleDefinition definition, ApplicabilityDecision applicability) {
        return release(definition, applicability, RELEASE_ID);
    }
    private RuleRelease release(RuleDefinition definition, ApplicabilityDecision applicability, String releaseId) {
        return release(definition, applicability, RuleRelease.Lifecycle.ACTIVE, true, APPROVAL, releaseId);
    }
    private RuleRelease release(RuleDefinition definition, ApplicabilityDecision applicability,
                                RuleRelease.Lifecycle lifecycle, boolean execution, String approval) {
        return release(definition, applicability, lifecycle, execution, approval, RELEASE_ID);
    }
    private RuleRelease release(RuleDefinition definition, ApplicabilityDecision applicability,
                                RuleRelease.Lifecycle lifecycle, boolean execution, String approval, String releaseId) {
        return new RuleRelease(definition.id(), definition, releaseId, "release-v1", lifecycle, execution,
                approval, AS_OF, Optional.of(LocalDate.of(2018, 1, 1)), Optional.of(LocalDate.of(2020, 1, 1)),
                List.of(), List.of(), Set.of(FactKey.CULTIVABLE_LAND), EVALUATOR_ID, EVALUATOR_VERSION,
                definition.definitionVersion(), ignored -> applicability);
    }
    private AssessmentContext context(Map<FactKey, List<FactObservation>> observations) {
        return new AssessmentContext("assessment-1", AS_OF, CUTOFF, "scope", "scope", EVALUATOR_ID,
                EVALUATOR_VERSION, "normalizer-v1", observations);
    }
    private Map<FactKey, List<FactObservation>> knownFacts(RuleDefinition definition, Map<FactKey, Object> overrides) {
        var result = new EnumMap<FactKey, List<FactObservation>>(FactKey.class);
        for (FactKey key : definition.inputConcepts())
            result.put(key, List.of(observation(key, KnowledgeState.KNOWN, overrides.getOrDefault(key, Boolean.TRUE), key.name())));
        return result;
    }
    private FactObservation observation(FactKey key, KnowledgeState state, Object value, String suffix) {
        return observation(key, state, value, suffix, "evidence-" + suffix, "source-" + suffix,
                Instant.parse("2019-01-01T00:00:00Z"), Optional.of(LocalDate.of(2018, 1, 1)),
                Optional.of(LocalDate.of(2020, 1, 1)), Optional.of("scope"));
    }
    private FactObservation observation(FactKey key, KnowledgeState state, Object value, String reference,
                                        String evidence, String source, Instant observedAt,
                                        Optional<LocalDate> from, Optional<LocalDate> to, Optional<String> jurisdiction) {
        Optional<FactContext.Verification> verification = state == KnowledgeState.KNOWN
                ? Optional.of(new FactContext.Verification("synthetic-check", reference, "synthetic-provider", "v1", observedAt, List.of(evidence)))
                : Optional.empty();
        return new FactObservation(key, state, state == KnowledgeState.KNOWN ? Optional.of(value) : Optional.empty(),
                verification, reference, List.of(evidence), List.of(source), observedAt, "normalizer-v1", from, to, jurisdiction,
                FactObservation.ObservationDimension.SUBSTANTIVE);
    }
}
