package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDefinition;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDimension;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleGovernance;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Evaluates individual approved rules only; it deliberately has no eligibility aggregation operation. */
public final class RuleEvaluatorEngine {
    private final RuleSelectionService selection;
    private final RuleReleaseRegistry releases;
    private final RuleEvaluatorRegistry evaluators;
    private final FactResolver resolver;

    public RuleEvaluatorEngine(RuleSelectionService selection, RuleReleaseRegistry releases,
                               RuleEvaluatorRegistry evaluators, FactResolver resolver) {
        this.selection = selection;
        this.releases = releases;
        this.evaluators = evaluators;
        this.resolver = resolver;
    }

    public List<EvaluationResult> evaluate(RuleSelection selectionInput, AssessmentContext context) {
        List<EvaluationResult> results = new ArrayList<>();
        for (RuleDefinition definition : selection.select(selectionInput)) {
            results.add(evaluateOne(definition, context));
        }
        return List.copyOf(results);
    }

    private EvaluationResult evaluateOne(RuleDefinition definition, AssessmentContext context) {
        RuleRelease release = releases.find(definition.id()).orElse(null);
        ApplicabilityDecision applicability = release == null
                ? ApplicabilityDecision.unresolved("NO_APPROVED_RELEASE",
                    "No governed approved release is supplied for this catalogue rule.")
                : ApplicabilityDecision.unresolved("APPLICABILITY_NOT_EVALUATED", "Applicability has not been evaluated before governance checks.");

        if (release == null) {
            return result(definition, context, null, EvaluationStatus.BLOCKED, applicability,
                    List.of("NO_APPROVED_RELEASE"),
                    "Catalogue entries are research metadata only; no approved executable release is available.",
                    List.of(), List.of(), List.of(), List.of("Approved release reference is absent."));
        }
        if (!release.ruleId().equals(definition.id()) || !sameCanonicalDefinition(definition, release.definition())
                || !release.releaseReference().equals(release.definition().governance().release()
                        .map(RuleGovernance.ApprovedRelease::id).orElse(""))) {
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability,
                    List.of("RELEASE_IDENTITY_MISMATCH"),
                    "The supplied release does not identify the selected canonical rule and approved release.",
                    List.of(), List.of(), List.of(), List.of());
        }
        if (release.definition().governance().lifecycle() != RuleGovernance.Lifecycle.ACTIVE
                || !release.definition().governance().executable()
                || (release.lifecycle() != RuleRelease.Lifecycle.APPROVED
                    && release.lifecycle() != RuleRelease.Lifecycle.ACTIVE)
                || !release.executionPermitted()) {
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability,
                    List.of("RELEASE_NOT_EXECUTABLE"), "Rule governance does not permit execution.",
                    List.of(), List.of(), List.of(), release.unresolvedGovernanceQuestions());
        }
        RuleGovernance.ApprovedRelease approved = release.definition().governance().release().orElse(null);
        if (approved == null || release.approvalReference().isBlank()
                || !release.approvalReference().equals(approved.approvalReference())
                || !release.releaseReference().equals(approved.id())) {
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability,
                    List.of("MISSING_OR_MISMATCHED_APPROVAL"),
                    "A matching approval reference is required before execution.",
                    List.of(), List.of(), List.of(), List.of("Approved release identity is incomplete or mismatched."));
        }
        if (release.approvedAt().isAfter(context.assessmentDate())) {
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability,
                    List.of("RELEASE_NOT_YET_APPROVED"), "The release approval postdates the assessment date.",
                    List.of(), List.of(), List.of(), List.of());
        }        if (release.effectiveFrom().isEmpty() || release.effectiveTo().isEmpty()) {
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability,
                    List.of("RELEASE_PERIOD_UNRESOLVED"),
                    "An approved release requires explicit effective-period boundaries.",
                    List.of(), List.of(), List.of(), List.of("Release effective period is incomplete."));
        }        if (!release.unresolvedGovernanceQuestions().isEmpty()) {
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability,
                    List.of("GOVERNANCE_QUESTIONS_UNRESOLVED"),
                    "Blocking governance questions remain unresolved.", List.of(), List.of(), List.of(),
                    release.unresolvedGovernanceQuestions());
        }
        if (!release.definitionVersion().equals(definition.definitionVersion())) {
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability,
                    List.of("DEFINITION_VERSION_MISMATCH"), "The release definition version does not match the canonical rule.",
                    List.of(), List.of(), List.of(), List.of());
        }
        if ((release.effectiveFrom().isPresent() && context.assessmentDate().isBefore(release.effectiveFrom().get()))
                || (release.effectiveTo().isPresent() && context.assessmentDate().isAfter(release.effectiveTo().get()))) {
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability,
                    List.of("RELEASE_OUTSIDE_VALIDITY"), "Assessment date is outside the approved release validity interval.",
                    List.of(), List.of(), List.of(), List.of());
        }
        if (!release.dependencies().isEmpty()) {
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability,
                    List.of("DEPENDENCIES_UNRESOLVED"),
                    "Declared dependencies are not resolved by this individual-rule engine.",
                    List.of(), List.of(), List.of(), release.dependencies().stream().map(RuleId::value).sorted().toList());
        }
        if (definition.dimension() != RuleDimension.SUBSTANTIVE) {
            return result(definition, context, release, EvaluationStatus.NOT_EXECUTABLE, applicability,
                    List.of("NON_SUBSTANTIVE_DIMENSION"),
                    "Administrative, payment and technical records cannot produce substantive eligibility decisions.",
                    List.of(), List.of(), List.of(), List.of());
        }
        try {
            applicability = release.applicabilityPolicy().determine(context);
            if (applicability == null) throw new IllegalStateException("Applicability policy returned no decision");
        } catch (RuntimeException failure) {
            return result(definition, context, release, EvaluationStatus.BLOCKED,
                    ApplicabilityDecision.unresolved("APPLICABILITY_FAILURE", "Applicability could not be established."),
                    List.of("APPLICABILITY_FAILURE"), "Applicability evaluation failed; no rule conclusion was produced.",
                    List.of(), List.of(), List.of(), List.of());
        }        if (applicability.status() == ApplicabilityStatus.NOT_APPLICABLE) {
            return result(definition, context, release, EvaluationStatus.NOT_APPLICABLE, applicability,
                    applicability.reasonCodes(), applicability.explanation(), List.of(), List.of(), List.of(), List.of());
        }
        if (applicability.status() == ApplicabilityStatus.UNRESOLVED) {
            return result(definition, context, release, EvaluationStatus.MANUAL_REVIEW_REQUIRED, applicability,
                    applicability.reasonCodes(), applicability.explanation(), List.of(), List.of(), List.of(),
                    List.of(applicability.explanation()));
        }

        Optional<RuleEvaluator> registered = evaluators.find(definition.id());
        if (registered.isEmpty()) {
            return result(definition, context, release, EvaluationStatus.NOT_EXECUTABLE, applicability,
                    List.of("UNSUPPORTED_RULE"), "No explicit evaluator implementation is registered for this canonical rule ID.",
                    List.of(), List.of(), List.of(), List.of());
        }
        RuleEvaluator evaluator = registered.get();
        if (!evaluator.evaluatorId().equals(release.evaluatorId())
                || !evaluator.evaluatorId().equals(context.evaluatorId())
                || !evaluator.implementationVersion().equals(release.evaluatorVersion())
                || !evaluator.implementationVersion().equals(context.evaluatorVersion())
                || !evaluator.requiredFacts().equals(release.requiredFacts())
                || !definition.inputConcepts().containsAll(release.requiredFacts())) {
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability,
                    List.of("EVALUATOR_CONTRACT_MISMATCH"),
                    "Evaluator identity, version or explicitly released fact mapping does not match the assessment contract.",
                    List.of(), List.of(), List.of(), List.of());
        }

        List<ResolvedFact> facts = resolver.resolveAll(release.requiredFacts().stream().sorted(java.util.Comparator.comparing(f -> f.name())).toList(), context);
        List<String> factRefs = facts.stream().flatMap(f -> f.factReferences().stream()).distinct().sorted().toList();
        List<String> evidenceRefs = facts.stream().flatMap(f -> f.evidenceReferences().stream()).distinct().sorted().toList();
        List<String> conflictRefs = facts.stream().flatMap(f -> f.conflictReferences().stream()).distinct().sorted().toList();
        List<ResolvedFact> missing = facts.stream()
                .filter(f -> f.state() != com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState.KNOWN).toList();
        if (!missing.isEmpty()) {
            boolean conflict = missing.stream().anyMatch(f ->
                    f.state() == com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState.CONFLICTING);
            return result(definition, context, release,
                    conflict ? EvaluationStatus.MANUAL_REVIEW_REQUIRED : EvaluationStatus.INSUFFICIENT_EVIDENCE,
                    applicability, List.of(conflict ? "FACT_CONFLICT" : "MATERIAL_FACT_UNRESOLVED"),
                    conflict ? "Competing observations are retained; no observation was selected as the winner."
                            : "One or more required facts are missing, stale, unavailable, incomplete or unverified.",
                    factRefs, evidenceRefs, conflictRefs,
                    missing.stream().map(f -> f.key() + ":" + f.state()).sorted().toList());
        }

        try {
            EvaluationDecision decision = evaluator.evaluate(new RuleEvaluation(definition, release, context, facts));
            if (decision == null) throw new IllegalStateException("Evaluator returned no decision");
            return result(definition, context, release, decision.status(), applicability, decision.reasonCodes(),
                    decision.explanation(), factRefs, evidenceRefs, conflictRefs, decision.unresolvedQuestions());
        } catch (RuntimeException failure) {
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability,
                    List.of("EVALUATOR_FAILURE"), "Evaluator failed; no substantive conclusion was produced.",
                    factRefs, evidenceRefs, conflictRefs, List.of());
        }
    }

    private static boolean sameCanonicalDefinition(RuleDefinition canonical, RuleDefinition released) {
        return canonical.id().equals(released.id())
                && canonical.originalId().equals(released.originalId())
                && canonical.dimension() == released.dimension()
                && canonical.inputConcepts().equals(released.inputConcepts())
                && canonical.sources().equals(released.sources())
                && canonical.sourceLocator().equals(released.sourceLocator())
                && canonical.provision().equals(released.provision())
                && canonical.applicability().equals(released.applicability())
                && canonical.researchNotes().equals(released.researchNotes())
                && canonical.definitionVersion().equals(released.definitionVersion())
                && canonical.sourceReferences().equals(released.sourceReferences());
    }

    private static EvaluationResult result(RuleDefinition definition, AssessmentContext context, RuleRelease release,
                                           EvaluationStatus status, ApplicabilityDecision applicability,
                                           List<String> reasons, String explanation, List<String> factRefs,
                                           List<String> evidenceRefs, List<String> conflicts, List<String> questions) {
        return new EvaluationResult(definition.id(), Optional.ofNullable(release).map(RuleRelease::releaseReference),
                status, applicability, reasons, explanation, factRefs, evidenceRefs, conflicts, questions,
                context.assessmentDate(), context.observationCutoff(), context.jurisdiction(),
                context.assessmentScope(), context.evaluatorId(), context.evaluatorVersion(),
                context.normalizerVersion(), release == null ? "none" : release.releaseVersion(),
                definition.definitionVersion(), definition.sourceReferences());
    }
}