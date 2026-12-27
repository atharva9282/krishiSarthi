package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import java.util.Objects;
import java.util.Set;

/** Versioned route-specific requirements supplied by an owning contract; contains no universal defaults. */
public record ProvenanceRequirementManifest(
        VersionReference routeRequirementVersion,
        Set<ProvenanceElement> requiredElements) {

    public ProvenanceRequirementManifest {
        EvidenceIdentifierValidation.requireReference(routeRequirementVersion, "routeRequirementVersion");
        Objects.requireNonNull(requiredElements, "requiredElements");
        requiredElements = Set.copyOf(requiredElements);
        if (requiredElements.isEmpty()) {
            throw new IllegalArgumentException("A route manifest must identify at least one required provenance element");
        }
    }
}
