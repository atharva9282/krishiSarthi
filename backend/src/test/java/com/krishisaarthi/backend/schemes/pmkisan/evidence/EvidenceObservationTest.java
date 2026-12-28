package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EvidenceObservationTest {
    private static final Instant T = Instant.parse("2024-01-01T00:00:00Z");
    private static final EvidenceSubjectReference SUBJECT = new EvidenceSubjectReference("synthetic-subject");
    private static final VersionReference ITEM = new VersionReference("item", "v1");

    @Test
    void availabilityStatesRemainDistinctAndDoNotRepresentEligibility() {
        assertEquals(EvidenceAvailability.RECEIVED, availability(EvidenceAvailability.RECEIVED, Optional.of(ITEM), Optional.empty()).status());
        assertEquals(EvidenceAvailability.NOT_PROVIDED, availability(EvidenceAvailability.NOT_PROVIDED, Optional.empty(), Optional.empty()).status());
        assertEquals(EvidenceAvailability.SOURCE_UNAVAILABLE, availability(EvidenceAvailability.SOURCE_UNAVAILABLE,
                Optional.empty(), Optional.of(new VersionReference("route", "v1"))).status());
        assertEquals(EvidenceAvailability.INACCESSIBLE, availability(EvidenceAvailability.INACCESSIBLE, Optional.of(ITEM), Optional.empty()).status());
        assertEquals(EvidenceAvailability.PENDING, availability(EvidenceAvailability.PENDING, Optional.empty(), Optional.empty()).status());
        assertEquals(EvidenceAvailability.WITHDRAWN, availability(EvidenceAvailability.WITHDRAWN, Optional.of(ITEM), Optional.empty()).status());
        assertEquals(EvidenceAvailability.INCOMPLETE, availability(EvidenceAvailability.INCOMPLETE, Optional.of(ITEM), Optional.empty()).status());
        assertThrows(IllegalArgumentException.class, () -> availability(EvidenceAvailability.RECEIVED, Optional.empty(), Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> availability(EvidenceAvailability.NOT_PROVIDED, Optional.of(ITEM), Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> availability(EvidenceAvailability.SOURCE_UNAVAILABLE, Optional.empty(), Optional.empty()));
        assertNotEquals(EvidenceAvailability.NOT_PROVIDED, EvidenceAvailability.SOURCE_UNAVAILABLE);
        assertNotEquals(EvidenceAvailability.PENDING, EvidenceAvailability.INACCESSIBLE);
    }

    @Test
    void attributionRecordsScopedAssessmentAndNeverInfersFromAvailability() {
        var notAssessed = attribution(AttributionStatus.NOT_ASSESSED, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
        assertEquals(AttributionStatus.NOT_ASSESSED, notAssessed.status());
        for (var status : List.of(AttributionStatus.PENDING, AttributionStatus.ATTRIBUTION_SUPPORTED,
                AttributionStatus.AUTHENTICITY_UNRESOLVED, AttributionStatus.UNABLE_TO_DETERMINE,
                AttributionStatus.MANUAL_REVIEW_REQUIRED)) {
            assertEquals(status, attribution(status, Optional.of("scope"), Optional.of("assessment"), Optional.of(T), Optional.empty()).status());
        }
        assertEquals(AttributionStatus.REJECTED_WITH_REASON,
                attribution(AttributionStatus.REJECTED_WITH_REASON, Optional.of("scope"), Optional.of("assessment"), Optional.of(T), Optional.of("synthetic reason")).status());
        assertThrows(IllegalArgumentException.class, () -> attribution(AttributionStatus.ATTRIBUTION_SUPPORTED,
                Optional.empty(), Optional.of("assessment"), Optional.of(T), Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> attribution(AttributionStatus.REJECTED_WITH_REASON,
                Optional.of("scope"), Optional.of("assessment"), Optional.of(T), Optional.empty()));
        var receivedButUnknown = observation("obs-a", availability(EvidenceAvailability.RECEIVED, Optional.of(ITEM), Optional.empty()),
                notAssessed, List.of(), List.of(), List.of());
        assertEquals(EvidenceAvailability.RECEIVED, receivedButUnknown.availability().status());
        assertEquals(AttributionStatus.NOT_ASSESSED, receivedButUnknown.attribution().status());
    }

    @Test
    void checksAreIndependentScopedAndDeterministicallyOrdered() {
        var format = check("z-check", EvidenceCheckType.FORMAT_VALIDATION, EvidenceCheckStatus.VERIFIED_FOR_CHECK);
        var review = check("a-check", EvidenceCheckType.HUMAN_REVIEW, EvidenceCheckStatus.PENDING);
        var failed = check("m-check", EvidenceCheckType.DOCUMENT_CONSISTENCY, EvidenceCheckStatus.FAILED_FOR_CHECK);
        var item = observation("obs-checks", availability(EvidenceAvailability.RECEIVED, Optional.of(ITEM), Optional.empty()),
                notAssessed(), List.of(format, review, failed), List.of(), List.of());
        assertEquals(List.of("a-check", "m-check", "z-check"), item.checks().stream().map(c -> c.checkId().value()).toList());
        assertEquals(EvidenceCheckStatus.VERIFIED_FOR_CHECK, item.checks().getLast().status());
        assertTrue(item.checks().getLast().verifierReference().isEmpty());
        assertTrue(item.checks().getLast().methodOrProviderReference().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> observation("bad-subject",
                availability(EvidenceAvailability.RECEIVED, Optional.of(ITEM), Optional.empty()), notAssessed(),
                List.of(new ScopedEvidenceCheck(new EvidenceCheckId("x"), EvidenceCheckType.OTHER,
                        EvidenceCheckStatus.NOT_PERFORMED, new EvidenceSubjectReference("different"), "scope", T,
                        Optional.empty(), Optional.empty(), Optional.empty(), List.of())), List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> check(" ", EvidenceCheckType.OTHER, EvidenceCheckStatus.PENDING));
        assertNotEquals(item.checks().get(0).status(), item.checks().get(1).status());
    }

    @Test
    void freshnessRequiresExplicitPolicyForConclusionsAndHasNoDurationRule() {
        var current = freshness("check", FreshnessStatus.CURRENT_FOR_CHECK, Optional.of("assessment-1"),
                Optional.of(new VersionReference("freshness-policy", "v7")), Optional.of(T), Optional.empty());
        var stale = freshness("check-2", FreshnessStatus.STALE, Optional.of("assessment-2"),
                Optional.of(new VersionReference("freshness-policy", "v7")), Optional.of(T), Optional.empty());
        assertEquals(FreshnessStatus.CURRENT_FOR_CHECK, current.status());
        assertEquals(FreshnessStatus.STALE, stale.status());
        assertEquals(FreshnessStatus.UNKNOWN, freshness("x", FreshnessStatus.UNKNOWN, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()).status());
        assertEquals(FreshnessStatus.NOT_ASSESSED, freshness("x", FreshnessStatus.NOT_ASSESSED, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()).status());
        assertEquals(FreshnessStatus.REQUIRES_REVIEW, freshness("x", FreshnessStatus.REQUIRES_REVIEW, Optional.empty(), Optional.empty(), Optional.empty(), Optional.of("policy unclear")).status());
        assertThrows(IllegalArgumentException.class, () -> freshness("x", FreshnessStatus.STALE,
                Optional.of("assessment"), Optional.empty(), Optional.of(T), Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> freshness("x", FreshnessStatus.NOT_ASSESSED,
                Optional.of("assessment"), Optional.empty(), Optional.empty(), Optional.empty()));
        var item = observation("obs-fresh", availability(EvidenceAvailability.RECEIVED, Optional.of(ITEM), Optional.empty()),
                attribution(AttributionStatus.ATTRIBUTION_SUPPORTED, Optional.of("scope"), Optional.of("a1"), Optional.of(T), Optional.empty()),
                List.of(check("check", EvidenceCheckType.SOURCE_ATTRIBUTION, EvidenceCheckStatus.VERIFIED_FOR_CHECK)), List.of(current), List.of());
        assertEquals(AttributionStatus.ATTRIBUTION_SUPPORTED, item.attribution().status());
        assertEquals(FreshnessStatus.CURRENT_FOR_CHECK, item.freshnessAssessments().getFirst().status());
    }

    @Test
    void provenanceIsRouteSpecificAndDoesNotFillMissingValues() {
        var complete = provenance(ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE, Set.of(ProvenanceElement.SOURCE_LOCATOR), Set.of(), "route-v1", "p1", T, Optional.empty());
        var incomplete = provenance(ProvenanceStatus.INCOMPLETE, Set.of(ProvenanceElement.OBSERVATION_TIME), Set.of(ProvenanceElement.SOURCE_LOCATOR), "route-v1", "p2", T, Optional.empty());
        var unknown = provenance(ProvenanceStatus.UNKNOWN, Set.of(), Set.of(), null, null, null, Optional.empty());
        var notAssessed = provenance(ProvenanceStatus.NOT_ASSESSED, Set.of(), Set.of(), null, null, null, Optional.empty());
        var notApplicable = provenance(ProvenanceStatus.NOT_APPLICABLE, Set.of(), Set.of(), null, null, null, Optional.of("no route applies"));
        assertEquals(ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE, complete.status());
        assertEquals(ProvenanceStatus.INCOMPLETE, incomplete.status());
        assertEquals(ProvenanceStatus.UNKNOWN, unknown.status());
        assertEquals(ProvenanceStatus.NOT_ASSESSED, notAssessed.status());
        assertEquals(ProvenanceStatus.NOT_APPLICABLE, notApplicable.status());
        assertThrows(IllegalArgumentException.class, () -> provenance(ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE,
                Set.of(), Set.of(ProvenanceElement.SOURCE_LOCATOR), "route-v1", "p1", T, Optional.empty()));
        assertEquals(ProvenanceStatus.INCOMPLETE, provenance(ProvenanceStatus.INCOMPLETE,
                Set.of(), Set.of(), "route-v1", "p1", T, Optional.empty()).status());
        assertThrows(IllegalArgumentException.class, () -> ProvenanceAssessment.notApplicable(" "));
        assertTrue(new EvidenceProvenance(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()).sourceIdentity().isEmpty());
    }

    @Test
    void supersessionPreservesHistoryAndValidatorReportsUnresolvedStructure() {
        var first = observation("old", availability(EvidenceAvailability.RECEIVED, Optional.of(ITEM), Optional.empty()),
                notAssessed(), List.of(), List.of(), List.of());
        var secondRef = new VersionReference("item", "v2");
        var supersedesOld = relation("rel-1", "old", SupersessionStatus.RECORDED);
        var second = observationWithReference("new", secondRef, List.of(supersedesOld));
        assertEquals(2, List.of(first, second).size());
        assertEquals("old", second.supersessionClaims().getFirst().predecessorId().value());
        assertTrue(EvidenceLineageValidator.inspect(List.of(first, second)).isEmpty());
        assertTrue(EvidenceLineageValidator.inspect(List.of(second)).stream()
                .anyMatch(i -> i.type() == EvidenceLineageIssue.Type.PREDECESSOR_NOT_IN_INPUT));
        assertThrows(IllegalArgumentException.class, () -> observationWithReference("self", ITEM,
                List.of(relation("self-link", "self", SupersessionStatus.RECORDED))));

        var a = observationWithReference("a", new VersionReference("item", "a"),
                List.of(relation("a-to-b", "b", SupersessionStatus.RECORDED)));
        var b = observationWithReference("b", new VersionReference("item", "b"),
                List.of(relation("b-to-a", "a", SupersessionStatus.RECORDED),
                        relation("b-pending", "a", SupersessionStatus.PENDING_REVIEW)));
        var issues = EvidenceLineageValidator.inspect(List.of(a, b));
        assertTrue(issues.stream().anyMatch(i -> i.type() == EvidenceLineageIssue.Type.CYCLE));
        assertFalse(issues.stream().anyMatch(i -> i.type() == EvidenceLineageIssue.Type.CONFLICTING_CLAIMS));
    }

    @Test
    void dimensionsAndEvidenceStatesRemainIndependent() {
        var unavailable = observation("admin-observation", availability(EvidenceAvailability.SOURCE_UNAVAILABLE,
                Optional.empty(), Optional.of(new VersionReference("source-route", "v1"))), notAssessed(), List.of(), List.of(), List.of());
        assertEquals(EvidenceDimension.SUBSTANTIVE, unavailable.dimension());
        assertEquals(EvidenceAvailability.SOURCE_UNAVAILABLE, unavailable.availability().status());
        assertEquals(AttributionStatus.NOT_ASSESSED, unavailable.attribution().status());
        assertTrue(unavailable.checks().isEmpty());
        assertTrue(unavailable.supersessionClaims().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> observation("bad-window", availability(EvidenceAvailability.RECEIVED,
                Optional.of(ITEM), Optional.empty()), notAssessed(), List.of(), List.of(), List.of(), Optional.of(T), Optional.empty()));
    }

    @Test
    void localProvenanceAssessmentMustMatchVersionedRequirementsAndExactProvenance() {
        var supplied = new EvidenceProvenance(Optional.of(new VersionReference("source", "v1")),
                Optional.empty(), Optional.of(T), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty());
        var manifest = new ProvenanceRequirementManifest(new VersionReference("route-requirements", "v2"),
                Set.of(ProvenanceElement.SOURCE_IDENTITY, ProvenanceElement.OBSERVATION_TIME));
        var assessment = ProvenanceAssessment.locallyValidated(manifest, supplied, "assessment-1", T);
        assertEquals(ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE, assessment.status());
        assertTrue(assessment.supports(supplied));
        var changed = new EvidenceProvenance(Optional.of(new VersionReference("source", "v2")),
                Optional.empty(), Optional.of(T), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty());
        assertFalse(assessment.supports(changed));
        assertThrows(IllegalArgumentException.class, () -> new ProvenanceRequirementManifest(
                new VersionReference("route-requirements", "empty"), Set.of()));
        var incomplete = ProvenanceAssessment.locallyValidated(manifest,
                new EvidenceProvenance(Optional.empty(), Optional.empty(), Optional.of(T), Optional.empty(),
                        Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()), "assessment-2", T);
        assertEquals(ProvenanceStatus.INCOMPLETE, incomplete.status());
        assertEquals(Set.of(ProvenanceElement.SOURCE_IDENTITY), incomplete.missingElements());
    }

    @Test
    void contextAndTemporalBoundsRemainExplicitWithoutChronologyInference() {
        assertEquals(ObservationContextStatus.NOT_SUPPLIED, ObservationContext.notSupplied().status());
        assertEquals(ObservationContextStatus.UNKNOWN, ObservationContext.unknown().status());
        assertThrows(IllegalArgumentException.class, () -> new ObservationContext(
                ObservationContextStatus.SUPPLIED, Optional.empty(), Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> ObservationContext.notApplicable(" "));
        var later = T.plusSeconds(86_400);
        var observation = observation("future-validity", availability(EvidenceAvailability.RECEIVED,
                Optional.of(ITEM), Optional.empty()), notAssessed(), List.of(), List.of(), List.of(),
                Optional.of(later), Optional.of(later));
        assertEquals(Optional.of(later), observation.validFrom());
        assertEquals(Optional.of(later), observation.validTo());
        assertThrows(IllegalArgumentException.class, () -> observation("reversed", availability(EvidenceAvailability.RECEIVED,
                Optional.of(ITEM), Optional.empty()), notAssessed(), List.of(), List.of(), List.of(),
                Optional.of(later), Optional.of(T)));
    }

    @Test
    void identifiersRejectAmbiguousWhitespaceAndControlsWithoutTruncatingLongValues() {
        assertThrows(IllegalArgumentException.class, () -> new EvidenceObservationId(" padded "));
        assertThrows(IllegalArgumentException.class, () -> new EvidenceCheckId("bad\ncheck"));
        String longId = "x".repeat(20_000);
        assertEquals(longId, new EvidenceObservationId(longId).value());
    }

    @Test
    void observationDefensivelyCopiesAndDeterministicallyOrdersNestedLists() {
        var z = check("z", EvidenceCheckType.OTHER, EvidenceCheckStatus.PENDING);
        var a = check("a", EvidenceCheckType.FORMAT_VALIDATION, EvidenceCheckStatus.NOT_PERFORMED);
        var input = new ArrayList<>(List.of(z, a));
        var item = observation("immutable", availability(EvidenceAvailability.RECEIVED, Optional.of(ITEM), Optional.empty()),
                notAssessed(), input, List.of(), List.of());
        int hash = item.hashCode();
        input.clear();
        assertEquals(List.of("a", "z"), item.checks().stream().map(c -> c.checkId().value()).toList());
        assertThrows(UnsupportedOperationException.class, () -> item.checks().clear());
        assertEquals(hash, item.hashCode());
        assertEquals(item, observation("immutable", availability(EvidenceAvailability.RECEIVED, Optional.of(ITEM), Optional.empty()),
                notAssessed(), List.of(a, z), List.of(), List.of()));
        assertNotEquals(item, observation("immutable", availability(EvidenceAvailability.RECEIVED, Optional.of(ITEM), Optional.empty()),
                notAssessed(), List.of(a), List.of(), List.of()));
    }

    private static EvidenceAvailabilityAssessment availability(EvidenceAvailability status, Optional<VersionReference> item,
            Optional<VersionReference> route) {
        return new EvidenceAvailabilityAssessment(status, item, route, T, Optional.empty());
    }

    private static AttributionAssessment notAssessed() {
        return attribution(AttributionStatus.NOT_ASSESSED, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    private static AttributionAssessment attribution(AttributionStatus status, Optional<String> scope,
            Optional<String> reference, Optional<Instant> at, Optional<String> reason) {
        return new AttributionAssessment(status, scope, reference, at, reason);
    }

    private static ScopedEvidenceCheck check(String id, EvidenceCheckType type, EvidenceCheckStatus status) {
        return new ScopedEvidenceCheck(new EvidenceCheckId(id), type, status, SUBJECT, "synthetic-scope", T,
                Optional.empty(), Optional.empty(), Optional.empty(), List.of());
    }

    private static FreshnessAssessment freshness(String id, FreshnessStatus status, Optional<String> ref,
            Optional<VersionReference> version, Optional<Instant> at, Optional<String> reason) {
        return new FreshnessAssessment(new EvidenceCheckId(id), status, ref, version, at, reason);
    }

    private static ProvenanceAssessment provenance(ProvenanceStatus status, Set<ProvenanceElement> present,
            Set<ProvenanceElement> missing, String route, String reference, Instant at, Optional<String> reason) {
        if (status == ProvenanceStatus.NOT_ASSESSED) return ProvenanceAssessment.notAssessed();
        if (status == ProvenanceStatus.UNKNOWN) return ProvenanceAssessment.unknown(Optional.empty(), reason);
        if (status == ProvenanceStatus.NOT_APPLICABLE) return ProvenanceAssessment.notApplicable(reason.orElseThrow());
        return ProvenanceAssessment.externalAssertion(status, new VersionReference("route-requirements", route),
                reference, at, present, missing, reason);
    }

    private static EvidenceSupersession relation(String id, String predecessor, SupersessionStatus status) {
        return new EvidenceSupersession(id, new EvidenceObservationId(predecessor), status,
                CorrectionCategory.CORRECTED_ITEM, Optional.of("synthetic correction"), T, Optional.empty());
    }

    private static EvidenceObservation observation(String id, EvidenceAvailabilityAssessment availability,
            AttributionAssessment attribution, List<ScopedEvidenceCheck> checks, List<FreshnessAssessment> freshness,
            List<EvidenceSupersession> supersessions) {
        return observation(id, availability, attribution, checks, freshness, supersessions, Optional.empty(), Optional.empty());
    }

    private static EvidenceObservation observation(String id, EvidenceAvailabilityAssessment availability,
            AttributionAssessment attribution, List<ScopedEvidenceCheck> checks, List<FreshnessAssessment> freshness,
            List<EvidenceSupersession> supersessions, Optional<Instant> validFrom, Optional<Instant> validTo) {
        return new EvidenceObservation(new EvidenceObservationId(id), SUBJECT, ITEM, "synthetic-fact-concept",
                EvidenceDimension.SUBSTANTIVE, ObservationContext.notSupplied(), availability, attribution, checks, freshness,
                new EvidenceProvenance(Optional.empty(), Optional.empty(), Optional.of(T), Optional.empty(), Optional.empty(),
                        Optional.empty(), Optional.empty(), Optional.empty()),
                provenance(ProvenanceStatus.NOT_ASSESSED, Set.of(), Set.of(), null, null, null, Optional.empty()),
                T, validFrom, validTo, supersessions);
    }

    private static EvidenceObservation observationWithReference(String id, VersionReference reference,
            List<EvidenceSupersession> supersessions) {
        return new EvidenceObservation(new EvidenceObservationId(id), SUBJECT, reference, "synthetic-fact-concept",
                EvidenceDimension.SUBSTANTIVE, ObservationContext.notSupplied(),
                availability(EvidenceAvailability.RECEIVED, Optional.of(reference), Optional.empty()),
                notAssessed(), List.of(), List.of(),
                new EvidenceProvenance(Optional.empty(), Optional.empty(), Optional.of(T), Optional.empty(), Optional.empty(),
                        Optional.empty(), Optional.empty(), Optional.empty()),
                provenance(ProvenanceStatus.NOT_ASSESSED, Set.of(), Set.of(), null, null, null, Optional.empty()),
                T, Optional.empty(), Optional.empty(), supersessions);
    }
}
