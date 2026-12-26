package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.CaseId;
import java.util.Objects;

/** A workspace for an applicant and a family observation, independent of registration. */
public record SchemeCase(CaseId id, Applicant applicant, Fact<FarmerFamily> family) {
    public SchemeCase {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(applicant, "applicant");
        Objects.requireNonNull(family, "family");
    }
}
