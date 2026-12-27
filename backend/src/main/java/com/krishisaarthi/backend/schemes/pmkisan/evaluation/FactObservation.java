package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** One immutable fact observation with explicit provenance and temporal bounds. */
public record FactObservation(
        FactKey key,
        KnowledgeState knowledgeState,
        Optional<Object> value,
        boolean verified,
        String factReference,
        List<String> evidenceReferences,
        LocalDate observedAt,
        Optional<LocalDate> validFrom,
        Optional<LocalDate> validTo,
        ObservationDimension dimension) {

    public FactObservation {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(knowledgeState, "knowledgeState");
        Objects.requireNonNull(value, "value");
        if (factReference == null || factReference.isBlank()) throw new IllegalArgumentException("factReference is required");
        evidenceReferences = List.copyOf(evidenceReferences);
        if (evidenceReferences.stream().anyMatch(s -> s == null || s.isBlank())) throw new IllegalArgumentException("Blank evidence reference");
        Objects.requireNonNull(observedAt, "observedAt");
        Objects.requireNonNull(validFrom, "validFrom");
        Objects.requireNonNull(validTo, "validTo");
        Objects.requireNonNull(dimension, "dimension");
        if ((knowledgeState == KnowledgeState.KNOWN) != value.isPresent()) throw new IllegalArgumentException("Only KNOWN observations carry a value");
        if (validFrom.isPresent() && validTo.isPresent() && validTo.get().isBefore(validFrom.get())) throw new IllegalArgumentException("Invalid validity interval");
    }

    public boolean validOn(LocalDate date) {
        return (validFrom.isEmpty() || !date.isBefore(validFrom.get()))
                && (validTo.isEmpty() || !date.isAfter(validTo.get()));
    }

    public enum ObservationDimension { SUBSTANTIVE, ADMINISTRATIVE, PAYMENT, TECHNICAL }
}
