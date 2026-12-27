package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Deterministic conservative resolution: it never chooses between distinct current observations. */
public final class FactResolver {
    public ResolvedFact resolve(FactKey key, AssessmentContext context) {
        List<FactObservation> all = context.observations().getOrDefault(key, List.of());
        List<FactObservation> current = all.stream()
                .filter(o -> o.dimension() == FactObservation.ObservationDimension.SUBSTANTIVE)
                .filter(o -> o.validOn(context.assessmentDate())).toList();
        List<String> refs = all.stream().map(FactObservation::factReference).distinct().toList();
        List<String> evidence = all.stream().flatMap(o -> o.evidenceReferences().stream()).distinct().toList();
        if (current.isEmpty()) {
            boolean stale = all.stream().anyMatch(o -> o.dimension() == FactObservation.ObservationDimension.SUBSTANTIVE);
            return new ResolvedFact(key, stale ? KnowledgeState.STALE : KnowledgeState.NOT_PROVIDED,
                    Optional.empty(), refs, evidence, List.of());
        }
        if (current.stream().anyMatch(o -> o.knowledgeState() == KnowledgeState.CONFLICTING)) {
            return new ResolvedFact(key, KnowledgeState.CONFLICTING, Optional.empty(), refs, evidence, refs);
        }
        if (current.stream().anyMatch(o -> o.knowledgeState() != KnowledgeState.KNOWN || !o.verified())) {
            KnowledgeState state = current.stream().anyMatch(o -> o.knowledgeState() == KnowledgeState.UNAVAILABLE) ? KnowledgeState.UNAVAILABLE
                    : current.stream().anyMatch(o -> o.knowledgeState() == KnowledgeState.INCOMPLETE) ? KnowledgeState.INCOMPLETE
                    : current.stream().anyMatch(o -> o.knowledgeState() == KnowledgeState.STALE) ? KnowledgeState.STALE
                    : current.stream().anyMatch(o -> o.knowledgeState() == KnowledgeState.NOT_APPLICABLE) ? KnowledgeState.NOT_APPLICABLE
                    : KnowledgeState.NOT_PROVIDED;
            return new ResolvedFact(key, state, Optional.empty(), refs, evidence, List.of());
        }
        List<Object> distinct = current.stream().map(o -> o.value().orElseThrow()).distinct().toList();
        if (distinct.size() != 1) return new ResolvedFact(key, KnowledgeState.CONFLICTING, Optional.empty(), refs, evidence, refs);
        return new ResolvedFact(key, KnowledgeState.KNOWN, Optional.of(distinct.getFirst()), refs, evidence, List.of());
    }

    public List<ResolvedFact> resolveAll(Iterable<FactKey> keys, AssessmentContext context) {
        List<ResolvedFact> facts = new ArrayList<>();
        for (FactKey key : keys) facts.add(resolve(key, context));
        return List.copyOf(facts);
    }
}
