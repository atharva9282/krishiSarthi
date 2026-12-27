package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.FamilyId;
import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.PersonId;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Membership observations can overlap or conflict; no current membership is inferred. */
public record FamilyHistory(FamilyId familyId, List<Membership> memberships) {
    public FamilyHistory {
        Objects.requireNonNull(familyId, "familyId");
        memberships = List.copyOf(memberships);
        if (memberships.stream().map(Membership::version).distinct().count() != memberships.size()) {
            throw new IllegalArgumentException("Duplicate membership version");
        }
    }

    public record Membership(VersionReference version, PersonId personId, Fact<FarmerFamily.Role> relationship,
                             DateWindow validity, Optional<Instant> recordedAt) {
        public Membership {
            Objects.requireNonNull(version, "version");
            Objects.requireNonNull(personId, "personId");
            Objects.requireNonNull(relationship, "relationship");
            Objects.requireNonNull(validity, "validity");
            Objects.requireNonNull(recordedAt, "recordedAt");
        }
    }
}
