package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.InterestId;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** An asserted event and linked interests. Its legal effect requires separate evidence. */
public record OwnershipEvent(Fact<Type> type, Fact<LocalDate> eventDate, List<InterestId> interests,
                             Optional<Details> details) {
    public OwnershipEvent {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(eventDate, "eventDate");
        Objects.requireNonNull(details, "details");
        interests = List.copyOf(interests);
        if (interests.stream().distinct().count() != interests.size()) {
            throw new IllegalArgumentException("Duplicate interest reference");
        }
        if (details.isPresent()) {
            var links = details.get().links();
            if (links.stream().distinct().count() != links.size()
                    || !interests.containsAll(links.stream().map(InterestLink::interestId).toList())) {
                throw new IllegalArgumentException("Invalid event-interest links");
            }
        }
    }

    public OwnershipEvent(Fact<Type> type, Fact<LocalDate> eventDate, List<InterestId> interests) {
        this(type, eventDate, interests, Optional.empty());
    }

    public record Details(VersionReference version, Fact<LocalDate> recordEntryDate,
                          Fact<LocalDate> operationalDate, List<InterestLink> links,
                          Fact<String> relationshipResolution) {
        public Details {
            Objects.requireNonNull(version, "version");
            Objects.requireNonNull(recordEntryDate, "recordEntryDate");
            Objects.requireNonNull(operationalDate, "operationalDate");
            Objects.requireNonNull(relationshipResolution, "relationshipResolution");
            links = List.copyOf(links);
        }
    }

    public record InterestLink(InterestId interestId, Role role) {
        public InterestLink {
            Objects.requireNonNull(interestId, "interestId");
            Objects.requireNonNull(role, "role");
        }
    }

    public enum Role { PRE_EVENT, POST_EVENT, RELATED }

    public enum Type { DEATH_SUCCESSION, SALE, GIFT, WILL, OTHER }
}
