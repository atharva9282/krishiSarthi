package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.ParcelId;
import java.util.Objects;

/** A parcel and its reported classification, with uncertainty retained. */
public record LandParcel(ParcelId id, Fact<String> jurisdiction, Fact<Classification> classification) {
    public LandParcel {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(jurisdiction, "jurisdiction");
        Objects.requireNonNull(classification, "classification");
    }

    public enum Classification { CULTIVABLE, NON_CULTIVABLE }
}
