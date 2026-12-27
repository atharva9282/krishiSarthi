package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Provenance for a particular observation; verification applies only to the named check. */
public record FactContext(FactKey key, Optional<Instant> observedAt, DateWindow validity,
                          Optional<String> jurisdiction, Optional<String> normalizationVersion,
                          Optional<Verification> verification) {
    public FactContext {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(observedAt, "observedAt");
        Objects.requireNonNull(validity, "validity");
        jurisdiction = requireNonblank(jurisdiction);
        normalizationVersion = requireNonblank(normalizationVersion);
        Objects.requireNonNull(verification, "verification");
    }

    private static Optional<String> requireNonblank(Optional<String> value) {
        Objects.requireNonNull(value);
        if (value.filter(String::isBlank).isPresent()) throw new IllegalArgumentException("Blank metadata");
        return value;
    }

    public record Verification(String check, String subjectReference, String provider, String sourceVersion, Instant verifiedAt,
                               List<String> references) {
        public Verification {
            if (check == null || check.isBlank() || subjectReference == null || subjectReference.isBlank()
                    || provider == null || provider.isBlank()
                    || sourceVersion == null || sourceVersion.isBlank()) {
                throw new IllegalArgumentException("Verification requires a named check and provenance");
            }
            Objects.requireNonNull(verifiedAt, "verifiedAt");
            references = List.copyOf(references);
            if (references.isEmpty() || references.stream().anyMatch(String::isBlank)) {
                throw new IllegalArgumentException("Verification requires source references");
            }
        }
    }
}
