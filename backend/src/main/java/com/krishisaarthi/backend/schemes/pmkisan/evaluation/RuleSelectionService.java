package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleCatalogue;
import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.util.List;

public final class RuleSelectionService {
    private final RuleCatalogue catalogue;
    public RuleSelectionService(RuleCatalogue catalogue) { this.catalogue = catalogue; }
    public List<com.krishisaarthi.backend.schemes.pmkisan.rules.RuleDefinition> select(RuleSelection selection) {
        return selection.ruleIds().stream().map(id -> catalogue.find(id).orElseThrow(() -> new IllegalArgumentException("Unknown rule: " + id.value()))).toList();
    }
}
