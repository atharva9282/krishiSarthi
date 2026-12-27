package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Resolves only observations that are temporally and contextually valid for the assessment. */
public final class FactResolver {
    public ResolvedFact resolve(FactKey key, AssessmentContext context) {
        List<FactObservation> substantive = context.observations().getOrDefault(key, List.of()).stream()
                .filter(o -> o.dimension() == FactObservation.ObservationDimension.SUBSTANTIVE).toList();
        List<FactObservation> recorded = substantive.stream()
                .filter(o -> !o.observedAt().isAfter(context.observationCutoff())).toList();
        if (recorded.isEmpty()) {
            return unresolved(key, KnowledgeState.NOT_PROVIDED, List.of());
        }

        List<FactObservation> inPeriod = recorded.stream()
                .filter(o -> o.validFrom().isPresent() && o.validTo().isPresent())
                .filter(o -> o.validOn(context.assessmentDate())).toList();
        if (inPeriod.isEmpty()) {
            boolean incomplete = recorded.stream().anyMatch(o -> o.validFrom().isEmpty() || o.validTo().isEmpty());
            if (incomplete) return unresolved(key, KnowledgeState.INCOMPLETE, recorded);
            boolean stale = recorded.stream().anyMatch(o -> o.validTo().isPresent()
                    && o.validTo().get().isBefore(context.assessmentDate()));
            return unresolved(key, stale ? KnowledgeState.STALE : KnowledgeState.NOT_PROVIDED, List.of());
        }

        List<FactObservation> contextMatches = inPeriod.stream()
                .filter(o -> o.jurisdiction().filter(context.jurisdiction()::equals).isPresent())
                .filter(o -> o.normalizerVersion().equals(context.normalizerVersion())).toList();
        if (contextMatches.isEmpty()) return unresolved(key, KnowledgeState.UNAVAILABLE, List.of());

        List<FactObservation> verified = contextMatches.stream()
                .filter(o -> o.knowledgeState() == KnowledgeState.KNOWN)
                .filter(FactObservation::verified)
                .filter(o -> !o.verification().orElseThrow().verifiedAt().isAfter(context.observationCutoff()))
                .toList();
        List<FactObservation> invalidVerification = contextMatches.stream()
                .filter(o -> o.knowledgeState() == KnowledgeState.KNOWN && !verified.contains(o)).toList();
        if (!invalidVerification.isEmpty()) {
            return unresolved(key, KnowledgeState.UNAVAILABLE, List.of());
        }
        List<FactObservation> unresolved = contextMatches.stream()
                .filter(o -> o.knowledgeState() != KnowledgeState.KNOWN).toList();
        if (!unresolved.isEmpty()) {
            KnowledgeState state = unresolved.stream().anyMatch(o -> o.knowledgeState() == KnowledgeState.CONFLICTING)
                    ? KnowledgeState.CONFLICTING : unresolved.getFirst().knowledgeState();
            return unresolved(key, state, state == KnowledgeState.CONFLICTING ? unresolved : List.of());
        }
        if (verified.isEmpty()) return unresolved(key, KnowledgeState.UNAVAILABLE, List.of());

        List<FactObservation> ordered = verified.stream().sorted(Comparator.comparing(FactObservation::factReference)).toList();
        List<Object> values = ordered.stream().map(o -> o.value().orElseThrow()).distinct().toList();
        if (values.size() > 1) {
            return new ResolvedFact(key, KnowledgeState.CONFLICTING, Optional.empty(),
                    identifiers(ordered, FactObservation::factReference), collect(ordered, FactObservation::evidenceReferences),
                    collect(ordered, FactObservation::sourceReferences), identifiers(ordered, FactObservation::factReference));
        }
        return new ResolvedFact(key, KnowledgeState.KNOWN, Optional.of(values.getFirst()),
                identifiers(ordered, FactObservation::factReference), collect(ordered, FactObservation::evidenceReferences),
                collect(ordered, FactObservation::sourceReferences), List.of());
    }

    public List<ResolvedFact> resolveAll(Iterable<FactKey> keys, AssessmentContext context) {
        List<ResolvedFact> facts = new ArrayList<>();
        for (FactKey key : keys) facts.add(resolve(key, context));
        return List.copyOf(facts);
    }

    private static ResolvedFact unresolved(FactKey key, KnowledgeState state, List<FactObservation> details) {
        List<FactObservation> ordered = details.stream().sorted(Comparator.comparing(FactObservation::factReference)).toList();
        List<String> refs = identifiers(ordered, FactObservation::factReference);
        return new ResolvedFact(key, state, Optional.empty(), refs, List.of(), List.of(),
                state == KnowledgeState.CONFLICTING ? refs : List.of());
    }

    private static List<String> collect(List<FactObservation> observations, java.util.function.Function<FactObservation, List<String>> values) {
        return observations.stream().flatMap(o -> values.apply(o).stream()).distinct().sorted().toList();
    }

    private static List<String> identifiers(List<FactObservation> observations, java.util.function.Function<FactObservation, String> value) {
        return observations.stream().map(value).distinct().sorted().toList();
    }
}