package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.FamilyId;
import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.PersonId;
import java.util.List;
import java.util.Objects;

/** A recorded family grouping. Membership alone does not establish eligibility. */
public record FarmerFamily(FamilyId id, List<Member> members) {
    public FarmerFamily {
        Objects.requireNonNull(id, "id");
        members = List.copyOf(members);
        if (members.stream().map(Member::personId).distinct().count() != members.size()) {
            throw new IllegalArgumentException("Duplicate family member");
        }
    }

    public enum Role { HUSBAND, WIFE, MINOR_CHILD }

    public record Member(PersonId personId, Fact<Role> role) {
        public Member {
            Objects.requireNonNull(personId, "personId");
            Objects.requireNonNull(role, "role");
        }
    }
}
