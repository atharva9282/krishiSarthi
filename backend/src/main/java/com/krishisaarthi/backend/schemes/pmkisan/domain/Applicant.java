package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.PersonId;
import java.util.Objects;

/** The person associated with an application, without a platform account mapping. */
public record Applicant(PersonId personId) {
    public Applicant { Objects.requireNonNull(personId, "personId"); }
}
