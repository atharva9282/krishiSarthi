package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.util.Set;

public interface RuleEvaluator {
    String ruleId();
    String evaluatorId();
    String implementationVersion();
    Set<FactKey> requiredFacts();
    EvaluationDecision evaluate(RuleEvaluation evaluation);
}