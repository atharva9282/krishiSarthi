package com.krishisaarthi.backend.schemes.pmkisan.rules;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Immutable research metadata. A definition carries no evaluator or activation authority. */
public record RuleDefinition(
        RuleId id, String originalId, String title, RuleCategory category, RuleDimension dimension,
        Set<FactKey> inputConcepts, List<SourceDocument> sources, String sourceLocator,
        String provision, String applicability, String researchNotes, String definitionVersion,
        Optional<LocalDate> effectiveFrom, Optional<LocalDate> effectiveTo) {
    public RuleDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(dimension, "dimension");
        inputConcepts = Set.copyOf(inputConcepts);
        sources = List.copyOf(sources);
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(effectiveTo, "effectiveTo");
        for (String text : List.of(originalId, title, sourceLocator, provision, applicability,
                researchNotes, definitionVersion)) {
            if (text.isBlank()) throw new IllegalArgumentException("Rule text must not be blank");
        }
        if (!originalId.matches("PMK-[A-Z0-9-]+-\\d{3}") || inputConcepts.isEmpty() || sources.isEmpty()) {
            throw new IllegalArgumentException("Rule needs an original ID, input concepts and sources");
        }
        if (effectiveFrom.isPresent() && effectiveTo.isPresent()
                && effectiveTo.get().isBefore(effectiveFrom.get())) {
            throw new IllegalArgumentException("Effective period is reversed");
        }
    }
}
