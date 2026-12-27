package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

public interface RuleEvaluator {
    String ruleId();
    String implementationVersion();
    EvaluationDecision evaluate(RuleEvaluation evaluation);
}
