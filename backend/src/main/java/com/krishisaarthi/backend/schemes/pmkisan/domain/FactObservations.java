package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.util.List;
import java.util.Objects;

/** Preserves competing observations without choosing a winner or normalizing them. */
public record FactObservations<T>(FactKey key, List<Fact<T>> observations) {
    public FactObservations {
        Objects.requireNonNull(key, "key");
        observations = List.copyOf(observations);
        for (Fact<T> observation : observations) {
            if (observation.context().isEmpty() || observation.context().get().key() != key) {
                throw new IllegalArgumentException("Observation must identify the same fact key");
            }
        }
    }
}
