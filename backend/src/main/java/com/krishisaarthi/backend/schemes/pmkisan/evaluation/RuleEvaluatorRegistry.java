package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class RuleEvaluatorRegistry {
    private final Map<RuleId, RuleEvaluator> evaluators;
    public RuleEvaluatorRegistry(List<RuleEvaluator> values) {
        Map<RuleId, RuleEvaluator> byId = new LinkedHashMap<>();
        for (RuleEvaluator evaluator : values) {
            RuleId id = new RuleId(evaluator.ruleId());
            if (evaluator.implementationVersion() == null || evaluator.implementationVersion().isBlank()) throw new IllegalArgumentException("Evaluator version required");
            if (byId.putIfAbsent(id, evaluator) != null) throw new IllegalArgumentException("Duplicate evaluator for " + id.value());
        }
        evaluators = Map.copyOf(byId);
    }
    public Optional<RuleEvaluator> find(RuleId id) { return Optional.ofNullable(evaluators.get(id)); }
    public boolean supports(RuleId id) { return evaluators.containsKey(id); }
}
