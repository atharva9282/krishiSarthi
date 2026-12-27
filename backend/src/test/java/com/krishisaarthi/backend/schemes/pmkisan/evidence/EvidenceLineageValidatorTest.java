package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EvidenceLineageValidatorTest {
    private static final Instant TIME = Instant.parse("2024-01-01T00:00:00Z");

    @Test
    void validatesLongAcyclicLineageWithoutRecursionAndIsOrderIndependent() {
        List<EvidenceObservation> chain = new ArrayList<>();
        for (int i = 0; i < 12_000; i++) {
            List<EvidenceSupersession> edges = i == 0 ? List.of() : List.of(relation("r" + i, id(i - 1), SupersessionStatus.RECORDED));
            chain.add(observation(id(i), edges));
        }
        assertTrue(EvidenceLineageValidator.inspect(chain).isEmpty());
        List<EvidenceObservation> reversed = new ArrayList<>(chain);
        java.util.Collections.reverse(reversed);
        assertEquals(EvidenceLineageValidator.inspect(chain), EvidenceLineageValidator.inspect(reversed));
    }

    @Test
    void reportsRecordedCyclesButIgnoresPendingEdgesForCycleDetection() {
        var a = observation("a", List.of(relation("ab", "b", SupersessionStatus.RECORDED)));
        var b = observation("b", List.of(relation("ba", "a", SupersessionStatus.RECORDED),
                relation("pending", "a", SupersessionStatus.PENDING_REVIEW)));
        var issues = EvidenceLineageValidator.inspect(List.of(a, b));
        assertEquals(1, issues.stream().filter(i -> i.type() == EvidenceLineageIssue.Type.CYCLE).count());
    }

    @Test
    void differentiatesMissingPredecessorCrossSubjectAndDuplicateObservation() {
        var missing = observation("new", List.of(relation("missing-link", "absent", SupersessionStatus.RECORDED)));
        var left = observation("left", List.of());
        var right = observation("right", SUBJECT_B, List.of(relation("cross", "left", SupersessionStatus.RECORDED)));
        var issues = EvidenceLineageValidator.inspect(List.of(missing, left, right, left));
        assertTrue(has(issues, EvidenceLineageIssue.Type.PREDECESSOR_NOT_IN_INPUT));
        assertTrue(has(issues, EvidenceLineageIssue.Type.CROSS_SUBJECT_RELATIONSHIP));
        assertTrue(has(issues, EvidenceLineageIssue.Type.DUPLICATE_OBSERVATION_ID));
    }

    @Test
    void distinguishesDifferentRelationshipsFromConflictingRepeatedRelationshipClaims() {
        var successor = observation("new", List.of(
                relation("rel-a", "old", SupersessionStatus.RECORDED),
                relation("rel-b", "old", SupersessionStatus.PENDING_REVIEW)));
        assertFalse(has(EvidenceLineageValidator.inspect(List.of(observation("old", List.of()), successor)),
                EvidenceLineageIssue.Type.CONFLICTING_CLAIMS));
        var sameRelationshipRecorded = observation("new", List.of(relation("same", "old", SupersessionStatus.RECORDED)));
        var sameRelationshipPending = observation("new", List.of(relation("same", "old", SupersessionStatus.PENDING_REVIEW)));
        var issues = EvidenceLineageValidator.inspect(List.of(observation("old", List.of()),
                sameRelationshipRecorded, sameRelationshipPending));
        assertTrue(has(issues, EvidenceLineageIssue.Type.DUPLICATE_RELATIONSHIP_ID));
        assertTrue(has(issues, EvidenceLineageIssue.Type.CONFLICTING_CLAIMS));
    }

    private static boolean has(List<EvidenceLineageIssue> issues, EvidenceLineageIssue.Type type) {
        return issues.stream().anyMatch(issue -> issue.type() == type);
    }

    private static String id(int index) { return "node-%05d".formatted(index); }

    private static final EvidenceSubjectReference SUBJECT_A = new EvidenceSubjectReference("subject-a");
    private static final EvidenceSubjectReference SUBJECT_B = new EvidenceSubjectReference("subject-b");

    private static EvidenceObservation observation(String id, List<EvidenceSupersession> edges) {
        return observation(id, SUBJECT_A, edges);
    }

    private static EvidenceObservation observation(String id, EvidenceSubjectReference subject, List<EvidenceSupersession> edges) {
        VersionReference item = new VersionReference("item-" + id, "v1");
        return new EvidenceObservation(new EvidenceObservationId(id), subject, item, "synthetic-concept",
                EvidenceDimension.SUBSTANTIVE, ObservationContext.notSupplied(),
                new EvidenceAvailabilityAssessment(EvidenceAvailability.RECEIVED, Optional.of(item), Optional.empty(), TIME, Optional.empty()),
                new AttributionAssessment(AttributionStatus.NOT_ASSESSED, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()),
                List.of(), List.of(), new EvidenceProvenance(Optional.empty(), Optional.empty(), Optional.of(TIME), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()), ProvenanceAssessment.notAssessed(),
                TIME, Optional.empty(), Optional.empty(), edges);
    }

    private static EvidenceSupersession relation(String relationship, String predecessor, SupersessionStatus status) {
        return new EvidenceSupersession(relationship, new EvidenceObservationId(predecessor), status,
                CorrectionCategory.CORRECTED_ITEM, Optional.of("synthetic reason"), TIME, Optional.empty());
    }
}
