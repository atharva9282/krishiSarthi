package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.AttributionAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.AttributionStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceAvailability;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceAvailabilityAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceCheckId;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceCheckStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceCheckType;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceDimension;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceObservation;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceObservationId;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceProvenance;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceSubjectReference;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceSupersession;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.FreshnessAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.FreshnessStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ObservationContext;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceElement;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ScopedEvidenceCheck;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizationTemporalTest {

    @Test
    void preservesDistinctTemporalBoundariesWithoutSubstitution() {
        Instant observedAt = Instant.parse("2024-06-15T10:30:00Z");
        Instant validFrom = Instant.parse("2025-06-01T00:00:00Z");
        Instant validTo = Instant.parse("2027-03-15T23:59:59Z");
        Instant checkAt = Instant.parse("2024-07-01T12:00:00Z");
        Instant freshnessAt = Instant.parse("2024-07-02T13:00:00Z");

        EvidenceObservation observation = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", freshnessAt, FreshnessStatus.CURRENT_FOR_CHECK)));
        EvidenceToFactMapping mapping = mapping(
                LocalDate.of(2024, 1, 1), LocalDate.of(2027, 12, 31), false, false);
        NormalizationContext context = context(
                LocalDate.of(2024, 6, 15),
                Instant.parse("2024-06-15T00:00:00Z"),
                "assessment-2024-06-15");

        NormalizationResult result = normalize(mapping, context, observation);
        assertEquals(NormalizationStatus.SUCCESS, result.status());
        FactObservation fact = result.normalizedObservations().get(0).factObservation();

        assertEquals(observedAt, fact.observedAt());
        assertEquals(Optional.of(LocalDate.of(2025, 6, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2027, 3, 15)), fact.validTo());
        assertEquals(checkAt, fact.verification().orElseThrow().verifiedAt());
        assertEquals(List.of("src-check-1"), fact.verification().orElseThrow().references());
        assertEquals("normalizer-v1", fact.normalizerVersion());
        assertEquals(Optional.of("KA"), fact.jurisdiction());

        assertNotEquals(observedAt, checkAt);
        assertNotEquals(observedAt, validFrom);
        assertNotEquals(observedAt, validTo);
        assertNotEquals(checkAt, freshnessAt);
        assertNotEquals(validFrom, validTo);
        assertNotEquals(LocalDate.of(2024, 6, 15), fact.validFrom().orElseThrow());
        assertNotEquals(LocalDate.of(2024, 7, 1), fact.validTo().orElseThrow());
    }

    @Test
    void eventAndSourceRecordClaimAreNotParsedAsTemporalFields() {
        String claim = "event-date=2020-01-01;source-record=2021-02-03";
        Instant observedAt = Instant.parse("2024-06-15T10:30:00Z");
        Instant validFrom = Instant.parse("2025-06-01T00:00:00Z");
        Instant validTo = Instant.parse("2027-03-15T23:59:59Z");
        Instant checkAt = Instant.parse("2024-07-01T12:00:00Z");

        EvidenceObservation observation = observation(
                "obs-1",
                claim,
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", observedAt.plusSeconds(7200), FreshnessStatus.CURRENT_FOR_CHECK)));
        EvidenceToFactMapping mapping = mapping(
                LocalDate.of(2024, 1, 1), LocalDate.of(2027, 12, 31), false, false);
        NormalizationContext context = context(
                LocalDate.of(2024, 6, 15),
                Instant.parse("2024-06-15T00:00:00Z"),
                "assessment-2024-06-15");

        NormalizationResult result = normalize(mapping, context, observation);
        assertEquals(NormalizationStatus.SUCCESS, result.status());
        FactObservation fact = result.normalizedObservations().get(0).factObservation();

        assertEquals(claim, fact.value().orElseThrow());
        assertEquals(observedAt, fact.observedAt());
        assertEquals(Optional.of(LocalDate.of(2025, 6, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2027, 3, 15)), fact.validTo());
        assertEquals(checkAt, fact.verification().orElseThrow().verifiedAt());
        assertNotEquals(LocalDate.of(2020, 1, 1), fact.validFrom().orElseThrow());
        assertNotEquals(LocalDate.of(2021, 2, 3), fact.validTo().orElseThrow());
    }

    @Test
    void narrowValidityWindowIsPreservedAndNotRecalculated() {
        Instant observedAt = Instant.parse("2024-06-15T10:30:00Z");
        Instant validFrom = Instant.parse("2026-02-01T00:00:00Z");
        Instant validTo = Instant.parse("2026-02-02T23:59:59Z");
        Instant checkAt = Instant.parse("2024-07-01T12:00:00Z");

        EvidenceObservation observation = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", observedAt.plusSeconds(7200), FreshnessStatus.CURRENT_FOR_CHECK)));
        EvidenceToFactMapping mapping = mapping(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), false, false);
        NormalizationContext context = context(
                LocalDate.of(2026, 2, 1),
                Instant.parse("2026-02-01T00:00:00Z"),
                "assessment-2026-02-01");

        NormalizationResult result = normalize(mapping, context, observation);
        assertEquals(NormalizationStatus.SUCCESS, result.status());
        FactObservation fact = result.normalizedObservations().get(0).factObservation();

        assertEquals(observedAt, fact.observedAt());
        assertEquals(Optional.of(LocalDate.of(2026, 2, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2026, 2, 2)), fact.validTo());
        assertEquals(checkAt, fact.verification().orElseThrow().verifiedAt());
        assertNotEquals(LocalDate.of(2024, 6, 15), fact.validFrom().orElseThrow());
        assertNotEquals(LocalDate.of(2024, 7, 1), fact.validTo().orElseThrow());
        assertNotEquals(observedAt, validFrom);
        assertNotEquals(checkAt, validTo);
    }

    @Test
    void staleEvidenceFollowsFreshnessBehavior() {
        Instant observedAt = Instant.parse("2024-06-15T10:30:00Z");
        Instant validFrom = Instant.parse("2025-06-01T00:00:00Z");
        Instant validTo = Instant.parse("2027-03-15T23:59:59Z");
        Instant checkAt = Instant.parse("2024-07-01T12:00:00Z");
        Instant freshnessAt = Instant.parse("2024-07-02T13:00:00Z");
        EvidenceToFactMapping mapping = freshnessMapping();
        NormalizationContext context = context(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "assessment-2026-01-01");

        EvidenceObservation stale = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", freshnessAt, FreshnessStatus.STALE)));
        NormalizationResult staleResult = normalize(mapping, context, stale);
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, staleResult.status());
        assertTrue(staleResult.normalizedObservations().isEmpty());
        assertFalse(staleResult.safeForFactResolution());
        assertTrue(staleResult.reasonCodes().contains("INSUFFICIENT_PROVENANCE"));

        EvidenceObservation current = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", freshnessAt, FreshnessStatus.CURRENT_FOR_CHECK)));
        NormalizationResult currentResult = normalize(mapping, context, current);
        assertEquals(NormalizationStatus.SUCCESS, currentResult.status());
        FactObservation fact = currentResult.normalizedObservations().get(0).factObservation();
        assertEquals(KnowledgeState.KNOWN, fact.knowledgeState());
        assertEquals(observedAt, fact.observedAt());
        assertEquals(Optional.of(LocalDate.of(2025, 6, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2027, 3, 15)), fact.validTo());
        assertEquals(checkAt, fact.verification().orElseThrow().verifiedAt());
        assertNotEquals(freshnessAt, fact.observedAt());
        assertNotEquals(freshnessAt, fact.verification().orElseThrow().verifiedAt());
        assertTrue(currentResult.safeForFactResolution());
    }

    @Test
    void freshnessReferenceAndTimeAreNotCarriedOrSubstituted() {
        Instant observedAt = Instant.parse("2024-06-15T10:30:00Z");
        Instant validFrom = Instant.parse("2025-06-01T00:00:00Z");
        Instant validTo = Instant.parse("2027-03-15T23:59:59Z");
        Instant checkAt = Instant.parse("2024-07-01T12:00:00Z");
        Instant freshnessA = Instant.parse("2024-07-02T13:00:00Z");
        Instant freshnessB = Instant.parse("2025-08-03T04:05:06Z");
        EvidenceToFactMapping mapping = freshnessMapping();
        NormalizationContext context = context(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "assessment-2026-01-01");

        EvidenceObservation first = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", freshnessA, FreshnessStatus.CURRENT_FOR_CHECK, "freshness-A", "policy-A")));
        EvidenceObservation second = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", freshnessB, FreshnessStatus.CURRENT_FOR_CHECK, "freshness-B", "policy-B")));

        NormalizationResult firstResult = normalize(mapping, context, first);
        NormalizationResult secondResult = normalize(mapping, context, second);

        assertEquals(firstResult, secondResult);
        assertEquals(NormalizationStatus.SUCCESS, firstResult.status());
        FactObservation fact = firstResult.normalizedObservations().get(0).factObservation();
        assertEquals(observedAt, fact.observedAt());
        assertEquals(checkAt, fact.verification().orElseThrow().verifiedAt());
        assertEquals(Optional.of(LocalDate.of(2025, 6, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2027, 3, 15)), fact.validTo());
        assertNotEquals(freshnessA, fact.observedAt());
        assertNotEquals(freshnessB, fact.verification().orElseThrow().verifiedAt());
        assertNotEquals(freshnessA, freshnessB);
        assertTrue(firstResult.safeForFactResolution());
    }

    @Test
    void historicalPinnedDatesAreStableAcrossRepeatedNormalization() {
        Instant observedAt = Instant.parse("2023-04-10T09:00:00Z");
        Instant validFrom = Instant.parse("2024-01-01T00:00:00Z");
        Instant validTo = Instant.parse("2026-12-31T23:59:59Z");
        Instant checkAt = Instant.parse("2023-04-11T10:00:00Z");
        Instant freshnessAt = Instant.parse("2023-04-12T11:00:00Z");

        EvidenceObservation observation = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", freshnessAt, FreshnessStatus.CURRENT_FOR_CHECK)));
        EvidenceToFactMapping mapping = mapping(
                LocalDate.of(2023, 1, 1), LocalDate.of(2026, 12, 31), false, false);
        NormalizationContext context = context(
                LocalDate.of(2023, 4, 15),
                Instant.parse("2023-04-15T00:00:00Z"),
                "assessment-2023-04-15");

        NormalizationResult first = normalize(mapping, context, observation);
        NormalizationResult second = normalize(mapping, context, observation);

        assertEquals(first, second);
        assertEquals(NormalizationStatus.SUCCESS, first.status());
        FactObservation fact = first.normalizedObservations().get(0).factObservation();
        assertEquals(observedAt, fact.observedAt());
        assertEquals(Optional.of(LocalDate.of(2024, 1, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2026, 12, 31)), fact.validTo());
        assertEquals(checkAt, fact.verification().orElseThrow().verifiedAt());
        assertEquals("normalizer-v1", fact.normalizerVersion());
        assertEquals(Optional.of("KA"), fact.jurisdiction());
        assertTrue(fact.observedAt().isBefore(Instant.now()));
        assertTrue(fact.verification().orElseThrow().verifiedAt().isBefore(Instant.now()));
        assertTrue(fact.validFrom().orElseThrow().isBefore(LocalDate.now()));
    }

    @Test
    void currentWallClockDoesNotReplaceHistoricalTimestamps() {
        Instant observedAt = Instant.parse("2023-04-10T09:00:00Z");
        Instant validFrom = Instant.parse("2024-01-01T00:00:00Z");
        Instant validTo = Instant.parse("2026-12-31T23:59:59Z");
        Instant checkAt = Instant.parse("2023-04-11T10:00:00Z");
        Instant freshnessAt = Instant.parse("2023-04-12T11:00:00Z");

        EvidenceObservation observation = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", freshnessAt, FreshnessStatus.CURRENT_FOR_CHECK)));
        EvidenceToFactMapping mapping = mapping(
                LocalDate.of(2023, 1, 1), LocalDate.of(2026, 12, 31), false, false);
        NormalizationContext context = context(
                LocalDate.of(2023, 4, 15),
                Instant.parse("2023-04-15T00:00:00Z"),
                "assessment-2023-04-15");

        Instant before = Instant.now();
        NormalizationResult result = normalize(mapping, context, observation);
        Instant after = Instant.now();

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        FactObservation fact = result.normalizedObservations().get(0).factObservation();
        assertEquals(observedAt, fact.observedAt());
        assertEquals(checkAt, fact.verification().orElseThrow().verifiedAt());
        assertEquals(Optional.of(LocalDate.of(2024, 1, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2026, 12, 31)), fact.validTo());
        assertTrue(fact.observedAt().isBefore(before));
        assertTrue(fact.verification().orElseThrow().verifiedAt().isBefore(before));
        assertNotEquals(Instant.now(), fact.observedAt());
        assertNotEquals(before, fact.observedAt());
        assertNotEquals(after, fact.observedAt());
    }

    @Test
    void assessmentCutoffAndReferenceDoNotAffectNormalization() {
        Instant observedAt = Instant.parse("2025-06-01T10:00:00Z");
        Instant validFrom = Instant.parse("2025-01-01T00:00:00Z");
        Instant validTo = Instant.parse("2026-12-31T23:59:59Z");
        Instant checkAt = Instant.parse("2025-06-02T10:00:00Z");
        Instant freshnessAt = Instant.parse("2025-06-03T10:00:00Z");

        EvidenceObservation observation = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", freshnessAt, FreshnessStatus.CURRENT_FOR_CHECK)));
        EvidenceToFactMapping mapping = mapping(
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), false, false);

        NormalizationResult oldCutoffOldReference = normalize(mapping, context(
                LocalDate.of(2025, 6, 1),
                Instant.parse("2024-01-01T00:00:00Z"),
                "assessment-old"), observation);
        NormalizationResult newCutoffNewReference = normalize(mapping, context(
                LocalDate.of(2025, 6, 1),
                Instant.parse("2026-12-31T23:59:59Z"),
                "assessment-new"), observation);
        NormalizationResult newCutoffOldReference = normalize(mapping, context(
                LocalDate.of(2025, 6, 1),
                Instant.parse("2026-12-31T23:59:59Z"),
                "assessment-old"), observation);
        NormalizationResult oldCutoffNewReference = normalize(mapping, context(
                LocalDate.of(2025, 6, 1),
                Instant.parse("2024-01-01T00:00:00Z"),
                "assessment-new"), observation);

        assertEquals(oldCutoffOldReference, newCutoffNewReference);
        assertEquals(oldCutoffOldReference, newCutoffOldReference);
        assertEquals(oldCutoffOldReference, oldCutoffNewReference);
        assertEquals(NormalizationStatus.SUCCESS, oldCutoffOldReference.status());
        FactObservation fact = oldCutoffOldReference.normalizedObservations().get(0).factObservation();
        assertEquals(observedAt, fact.observedAt());
        assertEquals(Optional.of(LocalDate.of(2025, 1, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2026, 12, 31)), fact.validTo());
        assertEquals(checkAt, fact.verification().orElseThrow().verifiedAt());
    }

    @Test
    void supersessionAndCorrectionTimeAreNotCarriedIntoFact() {
        Instant observedAt = Instant.parse("2024-06-15T10:30:00Z");
        Instant validFrom = Instant.parse("2025-06-01T00:00:00Z");
        Instant validTo = Instant.parse("2027-03-15T23:59:59Z");
        Instant checkAt = Instant.parse("2024-07-01T12:00:00Z");
        Instant freshnessAt = Instant.parse("2024-07-02T13:00:00Z");
        Instant correctionRecordedAt = Instant.parse("2024-08-01T00:00:00Z");

        EvidenceSupersession supersession = new EvidenceSupersession(
                "rel-1",
                new EvidenceObservationId("obs-0"),
                com.krishisaarthi.backend.schemes.pmkisan.evidence.SupersessionStatus.RECORDED,
                com.krishisaarthi.backend.schemes.pmkisan.evidence.CorrectionCategory.CORRECTED_ITEM,
                Optional.of("corrected item"),
                correctionRecordedAt,
                Optional.of("actor-1"));

        EvidenceObservation withSupersession = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                checkAt,
                freshnessAt,
                List.of(supersession));
        EvidenceObservation withoutSupersession = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                checkAt,
                freshnessAt,
                List.of());

        EvidenceToFactMapping mapping = mapping(
                LocalDate.of(2024, 1, 1), LocalDate.of(2027, 12, 31), false, false);
        NormalizationContext context = context(
                LocalDate.of(2024, 6, 15),
                Instant.parse("2024-06-15T00:00:00Z"),
                "assessment-2024-06-15");

        NormalizationResult withResult = normalize(mapping, context, withSupersession);
        NormalizationResult withoutResult = normalize(mapping, context, withoutSupersession);

        assertEquals(withResult, withoutResult);
        assertEquals(NormalizationStatus.SUCCESS, withResult.status());
        FactObservation fact = withResult.normalizedObservations().get(0).factObservation();
        assertEquals(observedAt, fact.observedAt());
        assertEquals(Optional.of(LocalDate.of(2025, 6, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2027, 3, 15)), fact.validTo());
        assertEquals(checkAt, fact.verification().orElseThrow().verifiedAt());
        assertNotEquals(correctionRecordedAt, fact.observedAt());
        assertNotEquals(correctionRecordedAt, fact.verification().orElseThrow().verifiedAt());
    }

    @Test
    void assessmentDateDrivesGovernanceButIsNotCopied() {
        Instant observedAt = Instant.parse("2024-06-15T10:30:00Z");
        Instant validFrom = Instant.parse("2025-06-01T00:00:00Z");
        Instant validTo = Instant.parse("2027-03-15T23:59:59Z");
        Instant checkAt = Instant.parse("2024-07-01T12:00:00Z");
        Instant freshnessAt = Instant.parse("2024-07-02T13:00:00Z");

        EvidenceObservation observation = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", freshnessAt, FreshnessStatus.CURRENT_FOR_CHECK)));
        EvidenceToFactMapping mapping = mapping(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), false, false);

        NormalizationResult firstJanuary = normalize(mapping, context(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "assessment-2026-01"), observation);
        NormalizationResult firstJune = normalize(mapping, context(
                LocalDate.of(2026, 6, 1),
                Instant.parse("2026-06-01T00:00:00Z"),
                "assessment-2026-06"), observation);

        assertEquals(firstJanuary, firstJune);
        assertEquals(NormalizationStatus.SUCCESS, firstJanuary.status());
        FactObservation fact = firstJanuary.normalizedObservations().get(0).factObservation();
        assertEquals(observedAt, fact.observedAt());
        assertEquals(Optional.of(LocalDate.of(2025, 6, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2027, 3, 15)), fact.validTo());
        assertEquals(checkAt, fact.verification().orElseThrow().verifiedAt());

        NormalizationResult outsideEffectivePeriod = normalize(mapping, context(
                LocalDate.of(2027, 6, 1),
                Instant.parse("2027-06-01T00:00:00Z"),
                "assessment-2027-06"), observation);
        assertEquals(NormalizationStatus.BLOCKED, outsideEffectivePeriod.status());
        assertTrue(outsideEffectivePeriod.normalizedObservations().isEmpty());
        assertFalse(outsideEffectivePeriod.safeForFactResolution());
    }

    @Test
    void validityOnAssessmentDateUsesSuppliedWindowNotObservationOrCheckDate() {
        Instant observedAt = Instant.parse("2024-06-15T10:30:00Z");
        Instant validFrom = Instant.parse("2026-02-01T00:00:00Z");
        Instant validTo = Instant.parse("2026-02-02T23:59:59Z");
        Instant checkAt = Instant.parse("2024-07-01T12:00:00Z");
        Instant freshnessAt = Instant.parse("2024-07-02T13:00:00Z");

        EvidenceObservation observation = observation(
                "obs-1",
                "land-record",
                observedAt,
                validFrom,
                validTo,
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", freshnessAt, FreshnessStatus.CURRENT_FOR_CHECK)));
        EvidenceToFactMapping mapping = mapping(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), false, true);

        NormalizationResult inside = normalize(mapping, context(
                LocalDate.of(2026, 2, 1),
                Instant.parse("2026-02-01T00:00:00Z"),
                "assessment-2026-02-01"), observation);
        assertEquals(NormalizationStatus.SUCCESS, inside.status());
        FactObservation fact = inside.normalizedObservations().get(0).factObservation();
        assertEquals(observedAt, fact.observedAt());
        assertEquals(Optional.of(LocalDate.of(2026, 2, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2026, 2, 2)), fact.validTo());
        assertEquals(checkAt, fact.verification().orElseThrow().verifiedAt());
        assertNotEquals(LocalDate.of(2024, 6, 15), fact.validFrom().orElseThrow());
        assertNotEquals(LocalDate.of(2024, 7, 1), fact.validTo().orElseThrow());

        NormalizationResult outside = normalize(mapping, context(
                LocalDate.of(2026, 3, 1),
                Instant.parse("2026-03-01T00:00:00Z"),
                "assessment-2026-03-01"), observation);
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, outside.status());
        assertTrue(outside.normalizedObservations().isEmpty());
        assertFalse(outside.safeForFactResolution());
    }

    private static NormalizationResult normalize(
            EvidenceToFactMapping mapping,
            NormalizationContext context,
            EvidenceObservation observation) {
        return new EvidenceToFactNormalizer()
                .normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                        List.of(observation),
                        Set.of(FactKey.LAND_RECORD),
                        context,
                        List.of(mapping)))
                .get(0);
    }

    private static NormalizationContext context(
            LocalDate assessmentDate,
            Instant observationCutoff,
            String assessmentReference) {
        return new NormalizationContext(
                assessmentDate,
                observationCutoff,
                "KA",
                "scope",
                "normalizer-v1",
                Optional.of("mapping-v1"),
                Optional.of("release-1"),
                Optional.of(assessmentReference));
    }

    private static EvidenceToFactMapping mapping(
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            boolean requiresFreshnessCurrent,
            boolean requiresValidityOnAssessmentDate) {
        return new EvidenceToFactMapping(
                "mapping-1",
                "mapping-v1",
                "land-route",
                Set.of("check-1"),
                EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                requiresFreshnessCurrent,
                false,
                null,
                false,
                Optional.empty(),
                false,
                requiresValidityOnAssessmentDate,
                FactKey.LAND_RECORD,
                FactObservation.ObservationDimension.SUBSTANTIVE,
                (observation, mappedMapping, ctx) -> new EvidenceToFactMapping.ConvertedFact(
                        KnowledgeState.KNOWN,
                        Optional.of(observation.claimOrFactConcept())),
                "scope",
                effectiveFrom,
                effectiveTo,
                MappingLifecycle.ACTIVE,
                "approval-1",
                LocalDate.of(2023, 1, 1),
                new MappingRelease("release-1", "release-v1"),
                true,
                Optional.empty(),
                Optional.empty());
    }

    private static EvidenceToFactMapping freshnessMapping() {
        return mapping(
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                true,
                false);
    }

    private static EvidenceToFactMapping validityMapping() {
        return mapping(
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                false,
                true);
    }

    private static EvidenceObservation observation(
            String id,
            String claim,
            Instant observedAt,
            Instant validFrom,
            Instant validTo,
            List<ScopedEvidenceCheck> checks,
            List<FreshnessAssessment> freshness) {
        Instant checkAt = checks.get(0).observedAt();
        Instant freshnessAt = freshness.get(0).assessedAt().orElse(observedAt.plusSeconds(7200));
        return observation(
                id,
                claim,
                observedAt,
                validFrom,
                validTo,
                checkAt,
                freshnessAt,
                observedAt.minusSeconds(86400),
                observedAt.plusSeconds(1),
                checks,
                freshness,
                completeExternalProvenance(id, freshnessAt.plusSeconds(3600)),
                provenance(id, observedAt.minusSeconds(86400), observedAt.plusSeconds(1)),
                ObservationContext.notSupplied(),
                receivedAvailability(),
                List.of());
    }

    private static EvidenceObservation observation(
            String id,
            String claim,
            Instant observedAt,
            Instant validFrom,
            Instant validTo,
            Instant checkAt,
            Instant freshnessAssessedAt,
            List<EvidenceSupersession> supersessions) {
        return observation(
                id,
                claim,
                observedAt,
                validFrom,
                validTo,
                checkAt,
                freshnessAssessedAt,
                observedAt.minusSeconds(86400),
                observedAt.plusSeconds(1),
                List.of(verifiedCheck("check-1", checkAt)),
                List.of(freshness("check-1", freshnessAssessedAt, FreshnessStatus.CURRENT_FOR_CHECK)),
                completeExternalProvenance(id, freshnessAssessedAt.plusSeconds(3600)),
                provenance(id, observedAt.minusSeconds(86400), observedAt.plusSeconds(1)),
                ObservationContext.notSupplied(),
                receivedAvailability(),
                supersessions);
    }

    private static EvidenceObservation observation(
            String id,
            String claim,
            Instant observedAt,
            Instant validFrom,
            Instant validTo,
            Instant checkAt,
            Instant freshnessAssessedAt,
            Instant provenanceAcquiredAt,
            Instant provenanceObservedAt,
            List<ScopedEvidenceCheck> checks,
            List<FreshnessAssessment> freshness,
            ProvenanceAssessment assessment,
            EvidenceProvenance provenance,
            ObservationContext context,
            EvidenceAvailabilityAssessment availability,
            List<EvidenceSupersession> supersessions) {
        return new EvidenceObservation(
                new EvidenceObservationId(id),
                new EvidenceSubjectReference("subject-1"),
                new VersionReference("evidence", "v1"),
                claim,
                EvidenceDimension.SUBSTANTIVE,
                context,
                availability,
                new AttributionAssessment(
                        AttributionStatus.NOT_ASSESSED,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty()),
                checks,
                freshness,
                provenance,
                assessment,
                observedAt,
                Optional.of(validFrom),
                Optional.of(validTo),
                supersessions);
    }

    private static ScopedEvidenceCheck verifiedCheck(String checkId, Instant observedAt) {
        return check(checkId, observedAt, EvidenceCheckStatus.VERIFIED_FOR_CHECK);
    }

    private static ScopedEvidenceCheck check(
            String checkId,
            Instant observedAt,
            EvidenceCheckStatus status) {
        return new ScopedEvidenceCheck(
                new EvidenceCheckId(checkId),
                EvidenceCheckType.SOURCE_ATTRIBUTION,
                status,
                new EvidenceSubjectReference("subject-1"),
                "scope",
                observedAt,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                List.of(new VersionReference("src-" + checkId, "v1")));
    }

    private static FreshnessAssessment freshness(
            String checkId,
            Instant assessedAt,
            FreshnessStatus status) {
        return freshness(checkId, assessedAt, status, "freshness-" + checkId, "freshness-policy");
    }

    private static FreshnessAssessment freshness(
            String checkId,
            Instant assessedAt,
            FreshnessStatus status,
            String assessmentReference,
            String policyVersion) {
        return new FreshnessAssessment(
                new EvidenceCheckId(checkId),
                status,
                Optional.of(assessmentReference),
                Optional.of(new VersionReference(policyVersion, "v1")),
                Optional.of(assessedAt),
                Optional.empty());
    }

    private static EvidenceProvenance provenance(String id, Instant acquiredAt, Instant observedAt) {
        return new EvidenceProvenance(
                Optional.empty(),
                Optional.of(acquiredAt),
                Optional.of(observedAt),
                Optional.empty(),
                Optional.empty(),
                Optional.of("locator-" + id),
                Optional.empty(),
                Optional.empty());
    }

    private static ProvenanceAssessment completeExternalProvenance(String id, Instant assessedAt) {
        return ProvenanceAssessment.externalAssertion(
                ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE,
                new VersionReference("route-requirements", "v1"),
                "assessment-external-" + id,
                assessedAt,
                Set.of(ProvenanceElement.SOURCE_LOCATOR),
                Set.of(),
                Optional.empty());
    }

    private static EvidenceAvailabilityAssessment receivedAvailability() {
        return new EvidenceAvailabilityAssessment(
                EvidenceAvailability.RECEIVED,
                Optional.of(new VersionReference("evidence", "v1")),
                Optional.empty(),
                Instant.parse("2026-01-01T00:00:00Z"),
                Optional.empty());
    }
}