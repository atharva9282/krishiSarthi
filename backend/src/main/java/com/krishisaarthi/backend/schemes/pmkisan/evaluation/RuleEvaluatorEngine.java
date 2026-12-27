package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDefinition;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDimension;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Evaluates selected individual rules only; deliberately has no aggregation or outcome operation. */
public final class RuleEvaluatorEngine {
    private final RuleSelectionService selection;
    private final RuleReleaseRegistry releases;
    private final RuleEvaluatorRegistry evaluators;
    private final FactResolver resolver;
    public RuleEvaluatorEngine(RuleSelectionService selection, RuleReleaseRegistry releases,
                               RuleEvaluatorRegistry evaluators, FactResolver resolver) {
        this.selection = selection; this.releases = releases; this.evaluators = evaluators; this.resolver = resolver;
    }
    public List<EvaluationResult> evaluate(RuleSelection selectionInput, AssessmentContext context) {
        List<EvaluationResult> results = new ArrayList<>();
        for (RuleDefinition definition : selection.select(selectionInput)) results.add(evaluateOne(definition, context));
        return List.copyOf(results);
    }
    private EvaluationResult evaluateOne(RuleDefinition definition, AssessmentContext context) {
        List<ResolvedFact> facts = resolver.resolveAll(definition.inputConcepts(), context);
        List<String> factRefs = facts.stream().flatMap(f -> f.factReferences().stream()).distinct().toList();
        List<String> evidenceRefs = facts.stream().flatMap(f -> f.evidenceReferences().stream()).distinct().toList();
        List<String> conflicts = facts.stream().flatMap(f -> f.conflictReferences().stream()).distinct().toList();
        RuleRelease release = releases.find(definition.id()).orElse(null);
        ApplicabilityDecision applicability = release == null
                ? ApplicabilityDecision.unresolved("NO_APPROVED_RELEASE", "No governed approved release is supplied for this catalogue rule.")
                : release.applicabilityPolicy().determine(context);
        if (release == null) return result(definition, context, null, EvaluationStatus.BLOCKED, applicability,
                List.of("NO_APPROVED_RELEASE"), "Catalogue entries are research metadata only; no approved executable release is available.", factRefs, evidenceRefs, conflicts, List.of("Approved release reference is absent."));
        if (release.lifecycle() != RuleRelease.Lifecycle.APPROVED && release.lifecycle() != RuleRelease.Lifecycle.ACTIVE)
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability, List.of("RULE_NOT_APPROVED"), "Rule lifecycle does not permit evaluation.", factRefs, evidenceRefs, conflicts, release.unresolvedGovernanceQuestions());
        if (!release.executionPermitted() || release.approvalReference().isBlank())
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability, List.of("EXECUTION_NOT_PERMITTED"), "Governance does not permit execution.", factRefs, evidenceRefs, conflicts, release.unresolvedGovernanceQuestions());
        if (!release.unresolvedGovernanceQuestions().isEmpty())
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability, List.of("GOVERNANCE_QUESTIONS_UNRESOLVED"), "Blocking governance questions remain unresolved.", factRefs, evidenceRefs, conflicts, release.unresolvedGovernanceQuestions());
        if (release.effectiveFrom().isPresent() && context.assessmentDate().isBefore(release.effectiveFrom().get())
                || release.effectiveTo().isPresent() && context.assessmentDate().isAfter(release.effectiveTo().get()))
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability, List.of("RELEASE_OUTSIDE_VALIDITY"), "Assessment date is outside the approved release validity interval.", factRefs, evidenceRefs, conflicts, List.of());
        if (!release.dependencies().isEmpty())
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability, List.of("DEPENDENCIES_UNRESOLVED"), "Rule dependencies are declared but this individual-rule engine does not silently resolve or skip them.", factRefs, evidenceRefs, conflicts, release.dependencies().stream().map(RuleId::value).toList());
        if (definition.dimension() != RuleDimension.SUBSTANTIVE)
            return result(definition, context, release, EvaluationStatus.BLOCKED, applicability, List.of("NON_SUBSTANTIVE_DIMENSION"), "Administrative, payment and technical catalogue entries are not substantive eligibility rules.", factRefs, evidenceRefs, conflicts, List.of());
        if (applicability.status() == ApplicabilityStatus.NOT_APPLICABLE)
            return result(definition, context, release, EvaluationStatus.NOT_APPLICABLE, applicability, List.of("RULE_NOT_APPLICABLE"), applicability.explanation(), factRefs, evidenceRefs, conflicts, List.of());
        if (applicability.status() == ApplicabilityStatus.UNRESOLVED)
            return result(definition, context, release, EvaluationStatus.MANUAL_REVIEW_REQUIRED, applicability, List.of("APPLICABILITY_UNRESOLVED"), applicability.explanation(), factRefs, evidenceRefs, conflicts, List.of(applicability.explanation()));
        Optional<RuleEvaluator> evaluator = evaluators.find(definition.id());
        if (evaluator.isEmpty()) return result(definition, context, release, EvaluationStatus.BLOCKED, applicability, List.of("UNSUPPORTED_RULE"), "No explicit evaluator implementation is registered for this canonical rule ID.", factRefs, evidenceRefs, conflicts, List.of());
        List<ResolvedFact> missing = facts.stream().filter(f -> f.state() != com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState.KNOWN).toList();
        if (!missing.isEmpty()) {
            boolean conflict = missing.stream().anyMatch(f -> f.state() == com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState.CONFLICTING);
            return result(definition, context, release, conflict ? EvaluationStatus.MANUAL_REVIEW_REQUIRED : EvaluationStatus.INSUFFICIENT_EVIDENCE,
                    applicability, List.of(conflict ? "FACT_CONFLICT" : "MATERIAL_FACT_UNRESOLVED"),
                    conflict ? "Conflicting observations are retained; no observation was selected as the winner." : "One or more material facts are missing, stale, unavailable, incomplete or unverified.",
                    factRefs, evidenceRefs, conflicts, missing.stream().map(f -> f.key() + ":" + f.state()).toList());
        }
        return result(definition, context, release, evaluator.get().evaluate(new RuleEvaluation(definition, release, context, facts)).status(),
                applicability, evaluator.get().evaluate(new RuleEvaluation(definition, release, context, facts)).reasonCodes(),
                evaluator.get().evaluate(new RuleEvaluation(definition, release, context, facts)).explanation(), factRefs, evidenceRefs, conflicts,
                evaluator.get().evaluate(new RuleEvaluation(definition, release, context, facts)).unresolvedQuestions());
    }
    private EvaluationResult result(RuleDefinition d, AssessmentContext c, RuleRelease r, EvaluationStatus s,
                                    ApplicabilityDecision a, List<String> codes, String explanation,
                                    List<String> factRefs, List<String> evidenceRefs, List<String> conflicts, List<String> questions) {
        return new EvaluationResult(d.id(), Optional.ofNullable(r).map(RuleRelease::releaseReference), s, a, codes, explanation,
                factRefs, evidenceRefs, conflicts, questions, c.assessmentDate(), c.assessmentScope(), c.evaluatorVersion(), d.definitionVersion());
    }
}
