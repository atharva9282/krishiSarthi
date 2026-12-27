package com.krishisaarthi.backend.schemes.pmkisan.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record Fact<T>(KnowledgeState state, Optional<T> value, List<String> evidenceReferences,
                      Optional<FactContext> context) {
    public Fact {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(context, "context");
        evidenceReferences = List.copyOf(evidenceReferences);
        if (evidenceReferences.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Evidence references must not be blank");
        }
        if ((state == KnowledgeState.KNOWN) != value.isPresent()) {
            throw new IllegalArgumentException("Only a known fact has a resolved value");
        }
    }

    /** M1 observations have no recorded context; absence never implies verification. */
    public Fact(KnowledgeState state, Optional<T> value, List<String> evidenceReferences) {
        this(state, value, evidenceReferences, Optional.empty());
    }

    public Fact<T> withContext(FactContext context) {
        return new Fact<>(state, value, evidenceReferences, Optional.of(context));
    }

    public static <T> Fact<T> known(T value, List<String> references) {
        return new Fact<>(KnowledgeState.KNOWN, Optional.of(value), references);
    }

    public static <T> Fact<T> unresolved(KnowledgeState state, List<String> references) {
        return new Fact<>(state, Optional.empty(), references);
    }
}
