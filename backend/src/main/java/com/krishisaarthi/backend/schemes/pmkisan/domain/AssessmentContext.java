package com.krishisaarthi.backend.schemes.pmkisan.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Inputs to a future assessment. References do not assert that snapshots have been persisted. */
public record AssessmentContext(VersionReference caseVersion, List<VersionReference> familyVersions,
                                List<VersionReference> landVersions, List<VersionReference> factVersions,
                                List<VersionReference> evidenceVersions, LocalDate asOfDate,
                                String jurisdiction, String scope, VersionReference ruleRelease,
                                String evaluatorVersion, String normalizerVersion,
                                List<String> sourceReferences, Optional<VersionReference> previousAssessment) {
    public AssessmentContext {
        Objects.requireNonNull(caseVersion, "caseVersion");
        familyVersions = List.copyOf(familyVersions);
        landVersions = List.copyOf(landVersions);
        factVersions = List.copyOf(factVersions);
        evidenceVersions = List.copyOf(evidenceVersions);
        Objects.requireNonNull(asOfDate, "asOfDate");
        Objects.requireNonNull(ruleRelease, "ruleRelease");
        Objects.requireNonNull(previousAssessment, "previousAssessment");
        for (String value : List.of(jurisdiction, scope, evaluatorVersion, normalizerVersion)) {
            if (value.isBlank()) throw new IllegalArgumentException("Assessment metadata must not be blank");
        }
        sourceReferences = List.copyOf(sourceReferences);
        if (sourceReferences.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Blank source reference");
        }
    }
}
