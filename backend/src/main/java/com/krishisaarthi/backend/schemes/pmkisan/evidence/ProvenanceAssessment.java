package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;

/** Route-specific statement about which provenance elements were required and supplied. */
public record ProvenanceAssessment(
        ProvenanceStatus status,
        VersionReference routeRequirementVersion,
        Set<ProvenanceElement> presentElements,
        Set<ProvenanceElement> missingElements,
        String assessmentReference,
        Instant assessedAt,
        String reason) {

    public ProvenanceAssessment {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(presentElements, "presentElements");
        Objects.requireNonNull(missingElements, "missingElements");
        presentElements = Set.copyOf(presentElements);
        missingElements = Set.copyOf(missingElements);
        if (!java.util.Collections.disjoint(presentElements, missingElements)) {
            throw new IllegalArgumentException("A provenance element cannot be both present and missing");
        }
        if (status == ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE || status == ProvenanceStatus.INCOMPLETE) {
            Objects.requireNonNull(routeRequirementVersion, "routeRequirementVersion");
            require(assessmentReference, "assessmentReference");
            Objects.requireNonNull(assessedAt, "assessedAt");
            if (status == ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE && !missingElements.isEmpty()) {
                throw new IllegalArgumentException("Complete provenance cannot have missing required elements");
            }
            if (status == ProvenanceStatus.INCOMPLETE && missingElements.isEmpty()) {
                throw new IllegalArgumentException("Incomplete provenance must identify a missing element");
            }
        } else if (status == ProvenanceStatus.NOT_APPLICABLE) {
            require(reason, "reason");
        }
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }
}
