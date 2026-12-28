package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.util.List;

public record RuleSelection(List<RuleId> ruleIds) {
    public RuleSelection {
        ruleIds = List.copyOf(ruleIds);
        if (ruleIds.stream().distinct().count() != ruleIds.size()) throw new IllegalArgumentException("Duplicate rule selection");
    }
}
