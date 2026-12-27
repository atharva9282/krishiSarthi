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
        RuleGovernance governance, List<RuleSourceReference> sourceReferences) {
    public RuleDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(dimension, "dimension");
        inputConcepts = Set.copyOf(inputConcepts);
        sources = List.copyOf(sources);
        Objects.requireNonNull(governance, "governance");
        sourceReferences = List.copyOf(sourceReferences);
        for (String text : List.of(originalId, title, sourceLocator, provision, applicability,
                researchNotes, definitionVersion)) {
            if (text.isBlank()) throw new IllegalArgumentException("Rule text must not be blank");
        }
        if (!originalId.matches("PMK-[A-Z0-9-]+-\\d{3}") || inputConcepts.isEmpty() || sources.isEmpty()) {
            throw new IllegalArgumentException("Rule needs an original ID, input concepts and sources");
        }
        if (!sourceReferences.stream().map(RuleSourceReference::document).toList().equals(sources)) {
            throw new IllegalArgumentException("Source references must correspond to source documents");
        }
    }

    public Optional<LocalDate> effectiveFrom() { return governance.applicability().period().from(); }
    public Optional<LocalDate> effectiveTo() { return governance.applicability().period().to(); }
}
