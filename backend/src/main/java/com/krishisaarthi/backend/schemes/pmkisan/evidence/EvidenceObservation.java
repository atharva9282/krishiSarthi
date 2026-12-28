package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Immutable in-memory evidence observation; it does not normalize facts or evaluate eligibility. */
public record EvidenceObservation(
        EvidenceObservationId id,
        EvidenceSubjectReference subject,
        VersionReference evidenceReference,
        String claimOrFactConcept,
        EvidenceDimension dimension,
        ObservationContext observationContext,
        EvidenceAvailabilityAssessment availability,
        AttributionAssessment attribution,
        List<ScopedEvidenceCheck> checks,
        List<FreshnessAssessment> freshnessAssessments,
        EvidenceProvenance provenance,
        ProvenanceAssessment provenanceAssessment,
        Instant observedAt,
        Optional<Instant> validFrom,
        Optional<Instant> validTo,
        List<EvidenceSupersession> supersessionClaims) {

    public EvidenceObservation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(subject, "subject");
        EvidenceIdentifierValidation.requireReference(evidenceReference, "evidenceReference");
        require(claimOrFactConcept, "claimOrFactConcept");
        Objects.requireNonNull(dimension, "dimension");
        Objects.requireNonNull(observationContext, "observationContext");
        Objects.requireNonNull(availability, "availability");
        availability.itemReference().ifPresent(item -> {
            if (!item.equals(evidenceReference)) {
                throw new IllegalArgumentException("Availability item reference must match the observation evidence reference");
            }
        });
        Objects.requireNonNull(attribution, "attribution");
        checks = immutableSorted(checks, Comparator.comparing(c -> c.checkId().value()), "checks");
        freshnessAssessments = immutableSorted(freshnessAssessments,
                Comparator.comparing(f -> f.checkId().value()), "freshnessAssessments");
        provenance = Objects.requireNonNull(provenance, "provenance");
        provenanceAssessment = Objects.requireNonNull(provenanceAssessment, "provenanceAssessment");
        if (provenanceAssessment.basis() == ProvenanceAssessmentBasis.LOCAL_ROUTE_VALIDATION
                && !provenanceAssessment.supports(provenance)) {
            throw new IllegalArgumentException("Locally validated provenance assessment must match supplied provenance");
        }
        Objects.requireNonNull(observedAt, "observedAt");
        Objects.requireNonNull(validFrom, "validFrom");
        Objects.requireNonNull(validTo, "validTo");
        if (validFrom.isPresent() != validTo.isPresent()) {
            throw new IllegalArgumentException("Validity bounds must both be supplied or both be absent");
        }
        if (validFrom.isPresent() && validTo.orElseThrow().isBefore(validFrom.orElseThrow())) {
            throw new IllegalArgumentException("validTo cannot precede validFrom");
        }
        supersessionClaims = immutableSorted(supersessionClaims,
                Comparator.comparing(EvidenceSupersession::relationshipId), "supersessionClaims");
        Set<String> checkIds = new HashSet<>();
        checks.forEach(c -> {
            if (!checkIds.add(c.checkId().value())) throw new IllegalArgumentException("Duplicate check ID");
            if (!c.subjectReference().equals(subject)) throw new IllegalArgumentException("Check subject must match observation subject");
        });
        Set<String> freshnessIds = new HashSet<>();
        freshnessAssessments.forEach(f -> {
            if (!freshnessIds.add(f.checkId().value())) throw new IllegalArgumentException("Duplicate freshness assessment for check");
            if (!checkIds.contains(f.checkId().value())) throw new IllegalArgumentException("Freshness must refer to a check on this observation");
        });
        Set<String> relationshipIds = new HashSet<>();
        supersessionClaims.forEach(s -> {
            if (s.predecessorId().equals(id)) throw new IllegalArgumentException("Observation cannot supersede itself");
            if (!relationshipIds.add(s.relationshipId())) throw new IllegalArgumentException("Duplicate relationship ID");
        });
    }

    private static <T> List<T> immutableSorted(List<T> values, Comparator<? super T> comparator, String name) {
        Objects.requireNonNull(values, name);
        return values.stream().map(v -> Objects.requireNonNull(v, name + " item")).sorted(comparator).toList();
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }
}
