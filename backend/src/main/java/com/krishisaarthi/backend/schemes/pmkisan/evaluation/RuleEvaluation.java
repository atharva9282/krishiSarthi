package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDefinition;
import java.util.List;

public record RuleEvaluation(RuleDefinition definition, RuleRelease release, AssessmentContext context, List<ResolvedFact> facts) {
    public RuleEvaluation { facts = List.copyOf(facts); }
    public ResolvedFact fact(com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey key) {
        return facts.stream().filter(f -> f.key() == key).findFirst().orElseThrow();
    }
}
