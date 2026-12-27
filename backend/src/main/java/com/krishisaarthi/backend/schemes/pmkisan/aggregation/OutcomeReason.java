package com.krishisaarthi.backend.schemes.pmkisan.aggregation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.util.List;
import java.util.Objects;

/** Stable explanation unit retained from contributing rule evaluations. */
public record OutcomeReason(String code, String message, List<RuleId> ruleIds,
                            List<String> factReferences, List<String> evidenceReferences,
                            List<String> sourceReasonCodes) {
    public OutcomeReason {
        if (code == null || code.isBlank() || message == null || message.isBlank()) throw new IllegalArgumentException("Reason code and message are required");
        ruleIds = ruleIds.stream().distinct().sorted(java.util.Comparator.comparing(RuleId::value)).toList();
        factReferences = factReferences.stream().distinct().sorted().toList();
        evidenceReferences = evidenceReferences.stream().distinct().sorted().toList();
        sourceReasonCodes = sourceReasonCodes.stream().distinct().sorted().toList();
    }
    public OutcomeReason(String code, String message, List<RuleId> ruleIds,
                         List<String> factReferences, List<String> evidenceReferences) {
        this(code, message, ruleIds, factReferences, evidenceReferences, List.of());
    }
}
