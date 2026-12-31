package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.domain.FactContext;
import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizedFactObservationTest {

    @Test
    void wrapsFactObservationWithoutReplacingIt() {
        FactObservation fact = factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty());
        NormalizedFactObservation normalized = new NormalizedFactObservation(
                fact, "obs-1", "mapping-1", "mapping-v1",
                List.of("check-1"), List.of("obs-1"), List.of(), List.of());

        assertSame(fact, normalized.factObservation());
        assertEquals("obs-1", normalized.evidenceObservationId());
        assertEquals("mapping-1", normalized.mappingId());
        assertEquals("mapping-v1", normalized.mappingVersion());
    }

    @Test
    void preservesSupportingCheckIdsInOrder() {
        NormalizedFactObservation normalized = new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                List.of("check-2", "check-1"), List.of("obs-1"), List.of(), List.of());

        assertEquals(List.of("check-2", "check-1"), normalized.supportingCheckIds());
    }

    @Test
    void preservesSupportingAndConflictingEvidenceObservationIds() {
        NormalizedFactObservation normalized = new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                List.of(), List.of("obs-1", "obs-2"), List.of("obs-3"), List.of());

        assertEquals(List.of("obs-1", "obs-2"), normalized.supportingEvidenceObservationIds());
        assertEquals(List.of("obs-3"), normalized.conflictingEvidenceObservationIds());
    }

    @Test
    void preservesNormalizationReasonsIncludingEmpty() {
        NormalizedFactObservation withReasons = new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                List.of(), List.of(), List.of(), List.of("MAPPING_APPLIED", "VALUE_CONVERTED"));
        assertEquals(List.of("MAPPING_APPLIED", "VALUE_CONVERTED"), withReasons.normalizationReasons());

        NormalizedFactObservation withoutReasons = new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                List.of(), List.of(), List.of(), List.of());
        assertTrue(withoutReasons.normalizationReasons().isEmpty());
    }

    @Test
    void copiesCheckListDefensivelyAndMakesItImmutable() {
        List<String> checks = new ArrayList<>(List.of("check-1"));
        NormalizedFactObservation normalized = new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                checks, List.of("obs-1"), List.of(), List.of());

        checks.add("check-2");
        checks.clear();
        assertEquals(List.of("check-1"), normalized.supportingCheckIds());
        assertThrows(UnsupportedOperationException.class, () -> normalized.supportingCheckIds().add("check-3"));
    }

    @Test
    void copiesSupportingAndConflictingEvidenceListsDefensivelyAndMakesThemImmutable() {
        List<String> supporting = new ArrayList<>(List.of("obs-1"));
        List<String> conflicting = new ArrayList<>(List.of("obs-2"));
        NormalizedFactObservation normalized = new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                List.of(), supporting, conflicting, List.of());

        supporting.add("obs-3");
        conflicting.add("obs-4");
        assertEquals(List.of("obs-1"), normalized.supportingEvidenceObservationIds());
        assertEquals(List.of("obs-2"), normalized.conflictingEvidenceObservationIds());
        assertThrows(UnsupportedOperationException.class, () -> normalized.supportingEvidenceObservationIds().add("obs-5"));
        assertThrows(UnsupportedOperationException.class, () -> normalized.conflictingEvidenceObservationIds().add("obs-6"));
    }

    @Test
    void rejectsNullFactObservation() {
        assertThrows(NullPointerException.class, () -> new NormalizedFactObservation(
                null, "obs-1", "mapping-1", "mapping-v1",
                List.of(), List.of(), List.of(), List.of()));
    }

    @Test
    void rejectsBlankEvidenceObservationIdMappingIdAndMappingVersion() {
        assertThrows(IllegalArgumentException.class, () -> new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "  ", "mapping-1", "mapping-v1",
                List.of(), List.of(), List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "  ", "mapping-v1",
                List.of(), List.of(), List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "  ",
                List.of(), List.of(), List.of(), List.of()));
    }

    @Test
    void rejectsNullListElementsAndNullListArguments() {
        List<String> withNull = new ArrayList<>();
        withNull.add(null);
        assertThrows(NullPointerException.class, () -> new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                withNull, List.of(), List.of(), List.of()));

        assertThrows(NullPointerException.class, () -> new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                null, List.of(), List.of(), List.of()));
    }

    @Test
    void preservesKnowledgeStateValueAndVerificationForKnownFact() {
        FactContext.Verification verification = new FactContext.Verification(
                "check-1", "subject-1", "verifier-1", "method-v1",
                Instant.parse("2026-01-02T00:00:00Z"), List.of("src-3"));
        FactObservation fact = factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.of(verification));
        NormalizedFactObservation normalized = new NormalizedFactObservation(
                fact, "obs-1", "mapping-1", "mapping-v1",
                List.of(), List.of(), List.of(), List.of());

        assertSame(fact, normalized.factObservation());
        assertEquals(KnowledgeState.KNOWN, normalized.factObservation().knowledgeState());
        assertEquals(Optional.of("value-1"), normalized.factObservation().value());
        assertSame(verification, normalized.factObservation().verification().orElseThrow());
    }

    @Test
    void preservesNonKnownKnowledgeStateAndEmptyValue() {
        FactObservation fact = factObservation(KnowledgeState.INCOMPLETE, Optional.empty(), Optional.empty());
        NormalizedFactObservation normalized = new NormalizedFactObservation(
                fact, "obs-1", "mapping-1", "mapping-v1",
                List.of(), List.of(), List.of(), List.of());

        assertEquals(KnowledgeState.INCOMPLETE, normalized.factObservation().knowledgeState());
        assertTrue(normalized.factObservation().value().isEmpty());
    }

    @Test
    void preservesSubstantiveDimension() {
        NormalizedFactObservation normalized = new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                List.of(), List.of(), List.of(), List.of());

        assertEquals(FactObservation.ObservationDimension.SUBSTANTIVE, normalized.factObservation().dimension());
    }

    @Test
    void preservesNonSubstantiveDimensionsWithoutPromotion() {
        for (FactObservation.ObservationDimension dimension : List.of(
                FactObservation.ObservationDimension.ADMINISTRATIVE,
                FactObservation.ObservationDimension.PAYMENT,
                FactObservation.ObservationDimension.TECHNICAL)) {
            NormalizedFactObservation normalized = new NormalizedFactObservation(
                    factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty(), dimension),
                    "obs-1", "mapping-1", "mapping-v1",
                    List.of(), List.of(), List.of(), List.of());

            assertEquals(dimension, normalized.factObservation().dimension());
            assertNotEquals(FactObservation.ObservationDimension.SUBSTANTIVE, normalized.factObservation().dimension());
        }
    }

    @Test
    void equalsForEquivalentInstancesWithDifferentListInstances() {
        NormalizedFactObservation first = new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                new ArrayList<>(List.of("check-1")), new ArrayList<>(List.of("obs-1")),
                new ArrayList<>(List.of("obs-2")), new ArrayList<>(List.of("REASON")));
        NormalizedFactObservation second = new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                new ArrayList<>(List.of("check-1")), new ArrayList<>(List.of("obs-1")),
                new ArrayList<>(List.of("obs-2")), new ArrayList<>(List.of("REASON")));

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void differsWhenMappingVersionOrReasonsDiffer() {
        NormalizedFactObservation base = new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                List.of(), List.of(), List.of(), List.of("REASON"));

        assertNotEquals(base, new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v2",
                List.of(), List.of(), List.of(), List.of("REASON")));

        assertNotEquals(base, new NormalizedFactObservation(
                factObservation(KnowledgeState.KNOWN, Optional.of("value-1"), Optional.empty()),
                "obs-1", "mapping-1", "mapping-v1",
                List.of(), List.of(), List.of(), List.of("OTHER")));
    }

    private static FactObservation factObservation(
            KnowledgeState knowledgeState, Optional<Object> value, Optional<FactContext.Verification> verification) {
        return factObservation(knowledgeState, value, verification, FactObservation.ObservationDimension.SUBSTANTIVE);
    }

    private static FactObservation factObservation(
            KnowledgeState knowledgeState, Optional<Object> value, Optional<FactContext.Verification> verification,
            FactObservation.ObservationDimension dimension) {
        return new FactObservation(
                FactKey.LAND_RECORD,
                knowledgeState,
                value,
                verification,
                "subject-1",
                List.of("ev-1", "src-1"),
                List.of("src-2", "src-1"),
                Instant.parse("2026-01-01T00:00:00Z"),
                "normalizer-v1",
                Optional.of(LocalDate.of(2026, 1, 1)),
                Optional.of(LocalDate.of(2026, 12, 31)),
                Optional.of("KA"),
                dimension);
    }
}