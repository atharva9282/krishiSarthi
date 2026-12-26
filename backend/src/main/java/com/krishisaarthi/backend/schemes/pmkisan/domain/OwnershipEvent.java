package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.InterestId;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** An asserted event and linked interests. Its legal effect requires separate evidence. */
public record OwnershipEvent(Fact<Type> type, Fact<LocalDate> eventDate, List<InterestId> interests) {
    public OwnershipEvent {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(eventDate, "eventDate");
        interests = List.copyOf(interests);
        if (interests.stream().distinct().count() != interests.size()) {
            throw new IllegalArgumentException("Duplicate interest reference");
        }
    }

    public enum Type { DEATH_SUCCESSION, SALE, GIFT, WILL, OTHER }
}
