package com.krishisaarthi.backend.schemes.pmkisan.domain;

import java.util.Objects;
import java.util.UUID;

/** Scheme-local references. These identifiers do not assert a platform or government identity. */
public final class DomainIds {
    private DomainIds() {}

    public record CaseId(UUID value) {
        public CaseId { Objects.requireNonNull(value, "value"); }
    }
    public record PersonId(UUID value) {
        public PersonId { Objects.requireNonNull(value, "value"); }
    }
    public record FamilyId(UUID value) {
        public FamilyId { Objects.requireNonNull(value, "value"); }
    }
    public record ParcelId(UUID value) {
        public ParcelId { Objects.requireNonNull(value, "value"); }
    }
    public record InterestId(UUID value) {
        public InterestId { Objects.requireNonNull(value, "value"); }
    }
}
