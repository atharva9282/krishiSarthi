package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.InterestId;
import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.ParcelId;
import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.PersonId;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record LandInterest(InterestId id, ParcelId parcelId, Fact<PersonId> recordedHolder,
                           Fact<LocalDate> recordEntryDate, List<String> recordReferences) {
    public LandInterest {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(parcelId, "parcelId");
        Objects.requireNonNull(recordedHolder, "recordedHolder");
        Objects.requireNonNull(recordEntryDate, "recordEntryDate");
        recordReferences = List.copyOf(recordReferences);
        if (recordReferences.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Record references must not be blank");
        }
    }
}
