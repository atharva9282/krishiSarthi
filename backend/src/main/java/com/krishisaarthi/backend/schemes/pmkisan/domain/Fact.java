package com.krishisaarthi.backend.schemes.pmkisan.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record Fact<T>(KnowledgeState state, Optional<T> value, List<String> evidenceReferences) {
    public Fact {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(value, "value");
        evidenceReferences = List.copyOf(evidenceReferences);
        if (evidenceReferences.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Evidence references must not be blank");
        }
        if ((state == KnowledgeState.KNOWN) != value.isPresent()) {
            throw new IllegalArgumentException("Only a known fact has a resolved value");
        }
    }

    public static <T> Fact<T> known(T value, List<String> references) {
        return new Fact<>(KnowledgeState.KNOWN, Optional.of(value), references);
    }

    public static <T> Fact<T> unresolved(KnowledgeState state, List<String> references) {
        return new Fact<>(state, Optional.empty(), references);
    }
}
