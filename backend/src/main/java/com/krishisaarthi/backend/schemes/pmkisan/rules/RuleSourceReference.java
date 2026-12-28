package com.krishisaarthi.backend.schemes.pmkisan.rules;

import java.util.Objects;
import java.util.Optional;

/** A source and its own clause/page locator. Web observations may have no page locator. */
public record RuleSourceReference(SourceDocument document, Optional<String> locator) {
    public RuleSourceReference {
        Objects.requireNonNull(document, "document");
        Objects.requireNonNull(locator, "locator");
        if (locator.filter(String::isBlank).isPresent()) throw new IllegalArgumentException("Blank locator");
    }
}
