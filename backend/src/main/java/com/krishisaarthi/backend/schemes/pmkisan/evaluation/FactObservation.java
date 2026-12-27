package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.domain.FactContext;
import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record FactObservation(
        FactKey key,
        KnowledgeState knowledgeState,
        Optional<Object> value,
        Optional<FactContext.Verification> verification,
        String factReference,
        List<String> evidenceReferences,
        List<String> sourceReferences,
        Instant observedAt,
        String normalizerVersion,
        Optional<LocalDate> validFrom,
        Optional<LocalDate> validTo,
        Optional<String> jurisdiction,
        ObservationDimension dimension) {
    public FactObservation {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(knowledgeState, "knowledgeState");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(verification, "verification");
        require(factReference, "factReference");
        evidenceReferences = clean(evidenceReferences, "evidence reference");
        sourceReferences = clean(sourceReferences, "source reference");
        Objects.requireNonNull(observedAt, "observedAt");
        require(normalizerVersion, "normalizerVersion");
        Objects.requireNonNull(validFrom, "validFrom");
        Objects.requireNonNull(validTo, "validTo");
        Objects.requireNonNull(jurisdiction, "jurisdiction");
        jurisdiction.ifPresent(v -> require(v, "jurisdiction"));
        Objects.requireNonNull(dimension, "dimension");
        if ((knowledgeState == KnowledgeState.KNOWN) != value.isPresent()) {
            throw new IllegalArgumentException("Only KNOWN observations carry a value");
        }
        if (validFrom.isPresent() && validTo.isPresent() && validTo.get().isBefore(validFrom.get())) {
            throw new IllegalArgumentException("Invalid validity interval");
        }
        verification.ifPresent(v -> {
            if (!v.subjectReference().equals(factReference)) throw new IllegalArgumentException("Verification subject mismatch");
        });
    }
    public boolean verified() { return verification.isPresent(); }
    public boolean validOn(LocalDate date) {
        return validFrom.isPresent() && validTo.isPresent()
                && !date.isBefore(validFrom.get()) && !date.isAfter(validTo.get());
    }
    private static List<String> clean(List<String> values, String label) {
        Objects.requireNonNull(values, label + "s");
        var result = values.stream().sorted().distinct().toList();
        if (result.stream().anyMatch(v -> v == null || v.isBlank())) throw new IllegalArgumentException("Blank " + label);
        return result;
    }
    private static void require(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }
    public enum ObservationDimension { SUBSTANTIVE, ADMINISTRATIVE, PAYMENT, TECHNICAL }
}