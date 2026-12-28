package com.krishisaarthi.backend.schemes.pmkisan.aggregation;

import com.krishisaarthi.backend.schemes.pmkisan.domain.EligibilityOutcome;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.EvaluationResult;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.EvaluationStatus;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDimension;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Pure aggregation of supplied evaluations. It never invokes a rule evaluator or an external service. */
public final class AssessmentAggregator {
    public AggregationResult aggregate(AggregationContext context, List<EvaluationResult> supplied) {
        var results = supplied.stream().sorted(Comparator.comparing(r -> r.ruleId().value())).toList();
        var nonSubstantive = new ArrayList<EvaluationResult>();
        var byId = new HashMap<RuleId, EvaluationResult>();
        var duplicate = false;
        for (var result : results) {
            var plan = context.rulePlans().get(result.ruleId());
            if (plan != null && plan.dimension() != RuleDimension.SUBSTANTIVE) nonSubstantive.add(result);
            if (byId.putIfAbsent(result.ruleId(), result) != null) duplicate = true;
        }
        if (context.approvedRelease().isEmpty() || !context.approvedRelease().get().approved()
                || !context.approvedRelease().get().appliesTo(context)) {
            return nonFinal(context, AggregationStatus.CONFIGURATION_ERROR, "APPROVED_RELEASE_REQUIRED",
                    "A single approved rule release is required; no eligibility outcome was produced.", List.of(), results, nonSubstantive);
        }
        if (duplicate) return nonFinal(context, AggregationStatus.INVALID_INPUT, "DUPLICATE_RULE_RESULT",
                "More than one result was supplied for a rule identifier.", List.of(), results, nonSubstantive);
        if (!context.rulePlans().keySet().containsAll(context.expectedSubstantiveRules())
                || context.expectedSubstantiveRules().stream().anyMatch(id -> context.rulePlans().get(id).dimension() != RuleDimension.SUBSTANTIVE)
                || context.rulePlans().entrySet().stream().anyMatch(e -> !context.expectedSubstantiveRules().contains(e.getKey()) && e.getValue().dimension() == RuleDimension.SUBSTANTIVE)) {
            return nonFinal(context, AggregationStatus.INVALID_INPUT, "RULE_PLAN_SCOPE_INVALID",
                    "The explicit substantive rule plan does not match the expected rule set.", List.of(), results, nonSubstantive);
        }
        var substantive = new HashMap<RuleId, EvaluationResult>();
        for (var id : context.expectedSubstantiveRules()) {
            var result = byId.get(id);
            if (result == null) return nonFinal(context, AggregationStatus.NOT_ASSESSABLE, "EXPECTED_RULE_RESULT_MISSING",
                    "A result required by the pinned aggregation plan is absent.", List.of(id), results, nonSubstantive);
            if (!consistent(context, result)) return nonFinal(context, AggregationStatus.INVALID_INPUT, "ASSESSMENT_CONTEXT_MISMATCH",
                    "A rule result does not match the date, scope, jurisdiction, release, or evaluator versions in the aggregation context.", List.of(id), results, nonSubstantive);
            if (result.status() == EvaluationStatus.BLOCKED || result.status() == EvaluationStatus.NOT_EXECUTABLE) {
                return nonFinal(context, AggregationStatus.NOT_ASSESSABLE, "RULE_EVALUATION_NOT_EXECUTABLE",
                        "A required rule result is blocked or not executable.", List.of(id), results, nonSubstantive);
            }
            substantive.put(id, result);
        }
        for (var result : results) {
            if (!context.expectedSubstantiveRules().contains(result.ruleId()) && !nonSubstantive.contains(result)) {
                return nonFinal(context, AggregationStatus.INVALID_INPUT, "UNEXPECTED_RULE_RESULT",
                        "A result was supplied outside the pinned substantive plan and known non-substantive plans.", List.of(result.ruleId()), results, nonSubstantive);
            }
        }

        var findings = new HashMap<RuleId, RuleFindingKind>();
        var reasons = new ArrayList<OutcomeReason>();
        for (var id : context.expectedSubstantiveRules().stream().sorted(Comparator.comparing(RuleId::value)).toList()) {
            var result = substantive.get(id);
            var kind = context.rulePlans().get(id).findings().get(result.status());
            if (kind == null) return nonFinal(context, AggregationStatus.NOT_ASSESSABLE, "AGGREGATION_RULE_COVERAGE_GAP",
                    "No reviewed aggregation classification is supplied for a rule status.", List.of(id), results, nonSubstantive);
            findings.put(id, kind);
            reasons.add(reason(kind, result));
            if (result.applicability().status() == com.krishisaarthi.backend.schemes.pmkisan.evaluation.ApplicabilityStatus.UNRESOLVED) {
                reasons.add(reason("LEGAL_INTERPRETATION_REQUIRED", result, "Rule applicability is unresolved for the supplied assessment context."));
                findings.put(id, RuleFindingKind.AUTHORITY_REVIEW_REQUIRED);
            }
            if (!result.conflicts().isEmpty() && kind != RuleFindingKind.MATERIAL_CONFLICT) {
                reasons.add(reason("MATERIAL_EVIDENCE_CONFLICT", result, "Material evidence conflicts remain unresolved."));
                findings.put(id, RuleFindingKind.MATERIAL_CONFLICT);
            }
            if (!result.unresolvedQuestions().isEmpty() && kind != RuleFindingKind.AUTHORITY_REVIEW_REQUIRED) {
                reasons.add(reason("LEGAL_INTERPRETATION_REQUIRED", result, "A rule result contains unresolved questions."));
                findings.put(id, RuleFindingKind.AUTHORITY_REVIEW_REQUIRED);
            }
        }

        var dependencyProblems = validateDependencies(context, substantive, findings);
        if (!dependencyProblems.isEmpty()) return nonFinal(context, AggregationStatus.NOT_ASSESSABLE,
                "DEPENDENCY_NOT_GOVERNED_OR_SATISFIED", "A declared dependency is missing, unreviewed, or not established.", dependencyProblems, results, nonSubstantive);

        var unresolvedExceptions = unresolvedExceptions(context, substantive, findings);
        var orderedReasons = stableReasons(reasons);
        if (findings.containsValue(RuleFindingKind.MATERIAL_CONFLICT)
                || findings.containsValue(RuleFindingKind.AUTHORITY_REVIEW_REQUIRED)
                || !unresolvedExceptions.isEmpty()) {
            if (!unresolvedExceptions.isEmpty()) orderedReasons = append(orderedReasons,
                    new OutcomeReason("APPLICABLE_EXCEPTION_UNRESOLVED", "A declared material exception could change a disqualifier but is not cleared.", unresolvedExceptions, List.of(), List.of()));
            return finalResult(context, EligibilityOutcome.MANUAL_REVIEW_REQUIRED, orderedReasons, substantive, nonSubstantive);
        }
        var disqualifiers = findings.entrySet().stream()
                .filter(e -> e.getValue() == RuleFindingKind.DISQUALIFIER_ESTABLISHED)
                .filter(e -> context.rulePlans().get(e.getKey()).materialExceptions().isEmpty()
                        || context.rulePlans().get(e.getKey()).materialExceptions().stream()
                        .anyMatch(exception -> findings.get(exception) != RuleFindingKind.EXCEPTION_ESTABLISHED))
                .map(Map.Entry::getKey).sorted(Comparator.comparing(RuleId::value)).toList();
        if (!disqualifiers.isEmpty()) return finalResult(context, EligibilityOutcome.INELIGIBLE, orderedReasons, substantive, nonSubstantive);
        if (findings.values().stream().anyMatch(k -> EnumSet.of(RuleFindingKind.REQUIRED_FACT_MISSING,
                RuleFindingKind.SOURCE_UNAVAILABLE, RuleFindingKind.EVIDENCE_STALE).contains(k))) {
            return finalResult(context, EligibilityOutcome.INSUFFICIENT_EVIDENCE, orderedReasons, substantive, nonSubstantive);
        }
        if (findings.containsValue(RuleFindingKind.OBJECTIVE_CONDITION_OUTSTANDING)) {
            return finalResult(context, EligibilityOutcome.CONDITIONAL, orderedReasons, substantive, nonSubstantive);
        }
        boolean hasPositiveRequirement = false;
        for (var id : context.expectedSubstantiveRules()) {
            var plan = context.rulePlans().get(id);
            var finding = findings.get(id);
            if (plan.requiredForPositiveCompletion()) {
                hasPositiveRequirement = true;
                if (finding != RuleFindingKind.REQUIREMENT_ESTABLISHED) return finalResult(context,
                        EligibilityOutcome.MANUAL_REVIEW_REQUIRED,
                        append(orderedReasons, new OutcomeReason("AGGREGATION_RULE_COVERAGE_GAP", "A required positive rule is not represented by an established requirement finding.", List.of(id), List.of(), List.of())), substantive, nonSubstantive);
            } else if (finding != RuleFindingKind.EXCEPTION_ESTABLISHED
                    && (!plan.exclusionsReviewed() || finding != RuleFindingKind.NO_DISQUALIFIER_ESTABLISHED
                    && finding != RuleFindingKind.NOT_APPLICABLE && finding != RuleFindingKind.DISQUALIFIER_ESTABLISHED)) {
                return finalResult(context, EligibilityOutcome.MANUAL_REVIEW_REQUIRED,
                        append(orderedReasons, new OutcomeReason("AGGREGATION_RULE_COVERAGE_GAP", "A relevant exclusion was not explicitly reviewed and cleared.", List.of(id), List.of(), List.of())), substantive, nonSubstantive);
            }
        }
        if (!hasPositiveRequirement || findings.values().stream().anyMatch(k -> k != RuleFindingKind.REQUIREMENT_ESTABLISHED
                && k != RuleFindingKind.NO_DISQUALIFIER_ESTABLISHED && k != RuleFindingKind.NOT_APPLICABLE
                && k != RuleFindingKind.EXCEPTION_ESTABLISHED && k != RuleFindingKind.DISQUALIFIER_ESTABLISHED)) {
            return finalResult(context, EligibilityOutcome.MANUAL_REVIEW_REQUIRED,
                    append(orderedReasons, new OutcomeReason("AGGREGATION_RULE_COVERAGE_GAP", "The combination of rule findings is not covered by the explicit aggregation plan.", idsWith(findings, null), List.of(), List.of())), substantive, nonSubstantive);
        }
        return finalResult(context, EligibilityOutcome.ELIGIBLE, orderedReasons, substantive, nonSubstantive);
    }

    private static List<RuleId> validateDependencies(AggregationContext c, Map<RuleId, EvaluationResult> results, Map<RuleId, RuleFindingKind> findings) {
        var problems = new ArrayList<RuleId>();
        for (var id : c.expectedSubstantiveRules()) {
            var plan = c.rulePlans().get(id);
            if (!plan.dependenciesReviewed()) { problems.add(id); continue; }
            for (var dependency : plan.dependencies()) {
                var kind = findings.get(dependency);
                if (!results.containsKey(dependency) || kind == null || !EnumSet.of(RuleFindingKind.REQUIREMENT_ESTABLISHED,
                        RuleFindingKind.NO_DISQUALIFIER_ESTABLISHED, RuleFindingKind.NOT_APPLICABLE,
                        RuleFindingKind.EXCEPTION_ESTABLISHED).contains(kind)) { problems.add(id); break; }
            }
        }
        return problems.stream().distinct().sorted(Comparator.comparing(RuleId::value)).toList();
    }

    private static List<RuleId> unresolvedExceptions(AggregationContext c, Map<RuleId, EvaluationResult> results, Map<RuleId, RuleFindingKind> findings) {
        var unresolved = new ArrayList<RuleId>();
        findings.forEach((id, kind) -> {
            if (kind != RuleFindingKind.DISQUALIFIER_ESTABLISHED) return;
            var plan = c.rulePlans().get(id);
            if (!plan.dependenciesReviewed() || !plan.exclusionsReviewed()) { unresolved.add(id); return; }
            for (var exception : plan.materialExceptions()) {
                if (!results.containsKey(exception) || findings.get(exception) != RuleFindingKind.EXCEPTION_ESTABLISHED) unresolved.add(exception);
            }
        });
        return unresolved.stream().distinct().sorted(Comparator.comparing(RuleId::value)).toList();
    }

    private static boolean consistent(AggregationContext c, EvaluationResult r) {
        var pin = c.approvedRelease().orElseThrow();
        return c.assessmentDate().equals(r.assessmentDate()) && c.observationCutoff().equals(r.observationCutoff())
                && c.jurisdiction().equals(r.jurisdiction()) && c.assessmentScope().equals(r.assessmentScope())
                && c.evaluatorId().equals(r.evaluatorId()) && c.evaluatorVersion().equals(r.evaluatorVersion())
                && c.normalizerVersion().equals(r.normalizerVersion()) && r.releaseReference().filter(pin.reference()::equals).isPresent()
                && pin.version().equals(r.releaseVersion());
    }
    private static AggregationResult nonFinal(AggregationContext c, AggregationStatus s, String code, String message,
                                              List<RuleId> ids, List<EvaluationResult> all, List<EvaluationResult> other) {
        var reason = new OutcomeReason(code, message, ids, List.of(), List.of());
        return new AggregationResult(s, Optional.empty(), c.assessmentDate(), c.observationCutoff(), c.jurisdiction(), c.assessmentScope(), c.aggregatorVersion(), List.of(reason), ids, all, other);
    }
    private static AggregationResult finalResult(AggregationContext c, EligibilityOutcome outcome, List<OutcomeReason> reasons,
                                                  Map<RuleId, EvaluationResult> results, List<EvaluationResult> other) {
        var evaluations = new ArrayList<>(results.values()); evaluations.addAll(other);
        return new AggregationResult(AggregationStatus.FINAL, Optional.of(outcome), c.assessmentDate(), c.observationCutoff(), c.jurisdiction(), c.assessmentScope(), c.aggregatorVersion(), stableReasons(reasons), results.keySet().stream().toList(), evaluations, other);
    }
    private static OutcomeReason reason(RuleFindingKind kind, EvaluationResult r) {
        String code = switch (kind) {
            case REQUIREMENT_ESTABLISHED -> "ELIGIBILITY_REQUIREMENTS_ESTABLISHED";
            case DISQUALIFIER_ESTABLISHED -> "SUBSTANTIVE_DISQUALIFIER_CONFIRMED";
            case NO_DISQUALIFIER_ESTABLISHED -> "NO_DISQUALIFIER_ESTABLISHED";
            case OBJECTIVE_CONDITION_OUTSTANDING -> "OBJECTIVE_SOURCE_CONDITION_OUTSTANDING";
            case REQUIRED_FACT_MISSING -> "REQUIRED_FACT_NOT_PROVIDED";
            case SOURCE_UNAVAILABLE -> "EVIDENCE_SOURCE_UNAVAILABLE";
            case EVIDENCE_STALE -> "EVIDENCE_STALE_FOR_ASSESSMENT";
            case MATERIAL_CONFLICT -> "MATERIAL_EVIDENCE_CONFLICT";
            case AUTHORITY_REVIEW_REQUIRED -> "LEGAL_INTERPRETATION_REQUIRED";
            case EXCEPTION_ESTABLISHED -> "MATERIAL_EXCEPTION_ESTABLISHED";
            case NOT_APPLICABLE -> "RULE_NOT_APPLICABLE";
        };
        return new OutcomeReason(code, r.explanation(), List.of(r.ruleId()), r.factReferences(), r.evidenceReferences(), r.reasonCodes());
    }
    private static OutcomeReason reason(String code, EvaluationResult r, String message) {
        return new OutcomeReason(code, message, List.of(r.ruleId()), r.factReferences(), r.evidenceReferences(), r.reasonCodes());
    }
    private static List<OutcomeReason> stableReasons(List<OutcomeReason> reasons) {
        return reasons.stream().collect(java.util.stream.Collectors.toMap(r -> r.code() + r.ruleIds() + r.factReferences() + r.evidenceReferences() + r.sourceReasonCodes(), r -> r,
                (a, b) -> a, java.util.TreeMap::new)).values().stream().toList();
    }
    private static List<OutcomeReason> append(List<OutcomeReason> base, OutcomeReason extra) { var copy = new ArrayList<>(base); copy.add(extra); return stableReasons(copy); }
    private static List<RuleId> idsWith(Map<RuleId, RuleFindingKind> findings, RuleFindingKind kind) {
        return findings.entrySet().stream().filter(e -> kind == null || e.getValue() == kind).map(Map.Entry::getKey).sorted(Comparator.comparing(RuleId::value)).toList();
    }
}
