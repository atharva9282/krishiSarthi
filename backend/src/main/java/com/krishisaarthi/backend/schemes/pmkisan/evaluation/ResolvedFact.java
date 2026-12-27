package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.util.List;
import java.util.Optional;

public record ResolvedFact(
        FactKey key,
        KnowledgeState state,
        Optional<Object> value,
        List<String> factReferences,
        List<String> evidenceReferences,
        List<String> sourceReferences,
        List<String> conflictReferences) {
    public ResolvedFact {
        factReferences = List.copyOf(factReferences);
        evidenceReferences = List.copyOf(evidenceReferences);
        sourceReferences = List.copyOf(sourceReferences);
        conflictReferences = List.copyOf(conflictReferences);
    }
}