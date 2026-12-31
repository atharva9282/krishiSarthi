package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.AttributionAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.AttributionStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.CorrectionCategory;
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
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ObservationContext;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceElement;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ScopedEvidenceCheck;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.SupersessionStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizationConflictTest {

    private static final Instant BASE = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant END = Instant.parse("2026-12-31T23:59:59Z");

    @Test
    void twoConflictingKnownValuesProduceConflictWithoutWinner() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation first = observation("obs-1", "value-1");
        EvidenceObservation second = observation("obs-2", "value-2");

        NormalizationResult result = normalize(List.of(first, second), mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertEquals(List.of("obs-1", "obs-2"), result.normalizedObservations().stream()
                .map(NormalizedFactObservation::evidenceObservationId).toList());
        assertEquals(List.of("obs-1", "obs-2"), result.conflictReferences());
        assertEquals(List.of("obs-1", "obs-2"), result.evidenceReferences());
        assertEquals(List.of("locator-obs-1", "locator-obs-2", "src-check-1"), result.sourceReferences());
        assertEquals(2, result.normalizedObservations().size());

        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.supportingEvidenceObservationIds());
            assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
            assertEquals(List.of("check-1"), normalized.supportingCheckIds());
            assertTrue(normalized.factObservation().verification().isPresent());
            assertEquals("subject-1", normalized.factObservation().factReference());
            assertEquals(Optional.of("KA"), normalized.factObservation().jurisdiction());
            assertEquals("mapping-1", normalized.mappingId());
            assertEquals("mapping-v1", normalized.mappingVersion());
        }

        assertEquals(BASE, result.normalizedObservations().get(0).factObservation().observedAt());
        assertEquals(BASE, result.normalizedObservations().get(1).factObservation().observedAt());
        assertEquals("obs-1", result.normalizedObservations().get(0).evidenceObservationId());
        assertEquals("obs-2", result.normalizedObservations().get(1).evidenceObservationId());
        assertEquals("value-1", first.claimOrFactConcept());
        assertEquals("value-2", second.claimOrFactConcept());
    }

    @Test
    void conflictingValuesWithDifferentTimestampsDoNotChooseTheNewest() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation older = observation("obs-old", "value-old", Instant.parse("2020-01-01T00:00:00Z"));
        EvidenceObservation newer = observation("obs-new", "value-new", Instant.parse("2025-06-01T00:00:00Z"));

        NormalizationResult first = normalize(List.of(older, newer), mapping, context);
        NormalizationResult second = normalize(List.of(newer, older), mapping, context);

        assertEquals(first, second);
        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, first.status());
        assertFalse(first.safeForFactResolution());
        assertEquals(List.of("obs-new", "obs-old"), first.conflictReferences());
        assertEquals(2, first.normalizedObservations().size());

        NormalizedFactObservation newFact = first.normalizedObservations().stream()
                .filter(item -> "obs-new".equals(item.evidenceObservationId()))
                .findFirst()
                .orElseThrow();
        NormalizedFactObservation oldFact = first.normalizedObservations().stream()
                .filter(item -> "obs-old".equals(item.evidenceObservationId()))
                .findFirst()
                .orElseThrow();

        assertEquals(Instant.parse("2025-06-01T00:00:00Z"), newFact.factObservation().observedAt());
        assertEquals(Instant.parse("2020-01-01T00:00:00Z"), oldFact.factObservation().observedAt());
        assertTrue(newFact.factObservation().value().isEmpty());
        assertTrue(oldFact.factObservation().value().isEmpty());
        assertEquals(KnowledgeState.CONFLICTING, newFact.factObservation().knowledgeState());
        assertEquals(KnowledgeState.CONFLICTING, oldFact.factObservation().knowledgeState());
    }

    @Test
    void conflictingValuesWithIdenticalTimestampsRemainConflicting() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        Instant sameTimestamp = Instant.parse("2024-05-05T05:05:05Z");
        EvidenceObservation first = observation("obs-1", "value-1", sameTimestamp);
        EvidenceObservation second = observation("obs-2", "value-2", sameTimestamp);

        NormalizationResult result = normalize(List.of(first, second), mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertEquals(List.of("obs-1", "obs-2"), result.conflictReferences());
        assertEquals(2, result.normalizedObservations().size());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(sameTimestamp, normalized.factObservation().observedAt());
            assertTrue(normalized.factObservation().value().isEmpty());
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
        }
    }

    @Test
    void reversedInputOrderDoesNotChangeConflictResult() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        List<EvidenceObservation> forward = List.of(
                observation("obs-3", "value-3"),
                observation("obs-1", "value-1"),
                observation("obs-2", "value-2"));
        List<EvidenceObservation> reversed = List.of(
                observation("obs-2", "value-2"),
                observation("obs-1", "value-1"),
                observation("obs-3", "value-3"));

        NormalizationResult forwardResult = normalize(forward, mapping, context);
        NormalizationResult reversedResult = normalize(reversed, mapping, context);

        assertEquals(forwardResult, reversedResult);
        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, forwardResult.status());
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), normalizedIds(forwardResult));
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), forwardResult.conflictReferences());
    }

    @Test
    void threeOrMoreConflictingValuesRetainEveryObservationAndReference() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        List<EvidenceObservation> observations = List.of(
                observation("obs-1", "value-1"),
                observation("obs-2", "value-2"),
                observation("obs-3", "value-3"),
                observation("obs-4", "value-4"));

        NormalizationResult result = normalize(observations, mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertEquals(List.of("obs-1", "obs-2", "obs-3", "obs-4"), normalizedIds(result));
        assertEquals(List.of("obs-1", "obs-2", "obs-3", "obs-4"), result.conflictReferences());
        assertEquals(List.of("obs-1", "obs-2", "obs-3", "obs-4"), result.evidenceReferences());
        assertEquals(
                List.of("locator-obs-1", "locator-obs-2", "locator-obs-3", "locator-obs-4", "src-check-1"),
                result.sourceReferences());
        assertEquals(4, result.normalizedObservations().size());

        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.supportingEvidenceObservationIds());
            assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
            assertEquals(List.of("check-1"), normalized.supportingCheckIds());
        }
    }

    @Test
    void multipleEvidenceItemsAggregateIntoOneConflictingFact() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        List<EvidenceObservation> observations = List.of(
                observation("obs-1", "value-1"),
                observation("obs-2", "value-2"),
                observation("obs-3", "value-3"));

        NormalizationResult result = normalize(observations, mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), normalizedIds(result));
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), result.conflictReferences());
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), result.evidenceReferences());
        assertEquals(
                List.of("locator-obs-1", "locator-obs-2", "locator-obs-3", "src-check-1"),
                result.sourceReferences());
        assertEquals(3, result.normalizedObservations().size());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.supportingEvidenceObservationIds());
            assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
        }
    }

    @Test
    void multipleObservationsFromSameEvidenceRouteRemainDistinct() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceProvenance sharedProvenance = simpleProvenance("shared", "locator-shared");
        EvidenceObservation first = observation(
                "obs-1",
                "value-1",
                "subject-1",
                BASE,
                List.of(verifiedCheck("check-1")),
                List.of(),
                sharedProvenance,
                ProvenanceAssessment.notAssessed(),
                receivedAvailability(),
                List.of());
        EvidenceObservation second = observation(
                "obs-2",
                "value-2",
                "subject-1",
                BASE,
                List.of(verifiedCheck("check-1")),
                List.of(),
                sharedProvenance,
                ProvenanceAssessment.notAssessed(),
                receivedAvailability(),
                List.of());

        NormalizationResult result = normalize(List.of(first, second), mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertEquals(List.of("obs-1", "obs-2"), normalizedIds(result));
        assertEquals(List.of("obs-1", "obs-2"), result.conflictReferences());
        assertEquals(List.of("obs-1", "obs-2"), result.evidenceReferences());
        assertEquals(List.of("locator-shared", "src-check-1"), result.sourceReferences());
        assertEquals(2, result.normalizedObservations().size());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.supportingEvidenceObservationIds());
            assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
        }
    }

    @Test
    void identicalValuesWithDifferentProvenanceDoNotConflictAndAreNotDeduplicated() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation first = observation("obs-1", "land-record");
        EvidenceObservation second = observation("obs-2", "land-record");

        NormalizationResult result = normalize(List.of(first, second), mapping, context);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.safeForFactResolution());
        assertEquals(List.of("obs-1", "obs-2"), normalizedIds(result));
        assertTrue(result.conflictReferences().isEmpty());
        assertEquals(List.of("obs-1", "obs-2"), result.evidenceReferences());
        assertEquals(
                List.of("locator-obs-1", "locator-obs-2", "src-check-1"),
                result.sourceReferences());
        assertEquals(2, result.normalizedObservations().size());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.KNOWN, normalized.factObservation().knowledgeState());
            assertEquals("land-record", normalized.factObservation().value().orElseThrow());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.supportingEvidenceObservationIds());
            assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
        }
    }

    @Test
    void repeatedIdenticalObservationObjectsAreNotDeduplicated() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation observation = observation("obs-1", "value-1");

        NormalizationResult result = normalize(List.of(observation, observation), mapping, context);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.safeForFactResolution());
        assertEquals(List.of("obs-1", "obs-1"), normalizedIds(result));
        assertEquals(List.of("obs-1"), result.evidenceReferences());
        assertTrue(result.conflictReferences().isEmpty());
        assertEquals(2, result.normalizedObservations().size());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.KNOWN, normalized.factObservation().knowledgeState());
            assertEquals("value-1", normalized.factObservation().value().orElseThrow());
            assertEquals(List.of("obs-1"), normalized.supportingEvidenceObservationIds());
            assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
        }
    }

    @Test
    void separatelyConstructedEquivalentObservationsProduceEquivalentResults() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        List<EvidenceObservation> first = List.of(
                observation("obs-1", "value-1"),
                observation("obs-2", "value-2"),
                observation("obs-3", "value-3"));
        List<EvidenceObservation> second = List.of(
                observation("obs-1", "value-1"),
                observation("obs-2", "value-2"),
                observation("obs-3", "value-3"));

        NormalizationResult firstResult = normalize(first, mapping, context);
        NormalizationResult secondResult = normalize(second, mapping, context);

        assertEquals(firstResult, secondResult);
        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, firstResult.status());
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), firstResult.conflictReferences());
    }

    @Test
    void conflictGroupingIsStableAcrossAllInputOrders() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation obs1 = observation("obs-1", "value-1");
        EvidenceObservation obs2 = observation("obs-2", "value-2");
        EvidenceObservation obs3 = observation("obs-3", "value-3");
        List<List<EvidenceObservation>> orders = List.of(
                List.of(obs1, obs2, obs3),
                List.of(obs1, obs3, obs2),
                List.of(obs2, obs1, obs3),
                List.of(obs2, obs3, obs1),
                List.of(obs3, obs1, obs2),
                List.of(obs3, obs2, obs1));

        NormalizationResult baseline = normalize(orders.get(0), mapping, context);

        for (List<EvidenceObservation> order : orders) {
            NormalizationResult result = normalize(order, mapping, context);
            assertEquals(baseline, result);
            assertEquals(List.of("obs-1", "obs-2", "obs-3"), normalizedIds(result));
            assertEquals(List.of("obs-1", "obs-2", "obs-3"), result.conflictReferences());
        }
    }

    @Test
    void conversionLevelConflictsRetainEveryConflictReference() {
        EvidenceToFactMapping mapping = mappingWithConverter((observation, mappedMapping, ctx) ->
                new EvidenceToFactMapping.ConvertedFact(KnowledgeState.CONFLICTING, Optional.empty()));
        NormalizationContext context = context();
        List<EvidenceObservation> observations = List.of(
                observation("obs-1", "value-1"),
                observation("obs-2", "value-2"),
                observation("obs-3", "value-3"));

        NormalizationResult result = normalize(observations, mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), normalizedIds(result));
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), result.conflictReferences());
        assertEquals(3, result.normalizedObservations().size());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.conflictingEvidenceObservationIds());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.supportingEvidenceObservationIds());
            assertEquals(List.of("check-1"), normalized.supportingCheckIds());
        }
    }

    @Test
    void conflictingEvidenceWithCompletenessAndSourceDifferencesDoesNotChooseWinner() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation complete = observation(
                "obs-complete",
                "value-complete",
                "subject-1",
                BASE,
                List.of(verifiedCheck("check-1"), verifiedCheck("check-2")),
                List.of(),
                simpleProvenance("obs-complete"),
                completeExternalProvenance("obs-complete"),
                receivedAvailability(),
                List.of());
        EvidenceObservation limited = observation(
                "obs-limited",
                "value-limited",
                "subject-1",
                BASE,
                List.of(verifiedCheck("check-1")),
                List.of(),
                simpleProvenance("obs-limited"),
                ProvenanceAssessment.notAssessed(),
                receivedAvailability(),
                List.of());

        NormalizationResult result = normalize(List.of(complete, limited), mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertEquals(List.of("obs-complete", "obs-limited"), normalizedIds(result));
        assertEquals(List.of("obs-complete", "obs-limited"), result.conflictReferences());
        assertEquals(List.of("obs-complete", "obs-limited"), result.evidenceReferences());
        assertTrue(result.sourceReferences().containsAll(List.of(
                "locator-obs-complete",
                "locator-obs-limited",
                "src-check-1",
                "src-check-2")));
        assertEquals(2, result.normalizedObservations().size());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.supportingEvidenceObservationIds());
            assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
        }
    }

    @Test
    void conflictingEvidenceWithFailedExtraCheckDoesNotChooseWinner() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation withFailedCheck = observation(
                "obs-with-failed",
                "value-with-failed",
                "subject-1",
                BASE,
                List.of(verifiedCheck("check-1"), failedCheck("check-2", EvidenceCheckStatus.FAILED_FOR_CHECK)),
                List.of(),
                simpleProvenance("obs-with-failed"),
                ProvenanceAssessment.notAssessed(),
                receivedAvailability(),
                List.of());
        EvidenceObservation clean = observation("obs-clean", "value-clean");

        NormalizationResult result = normalize(List.of(withFailedCheck, clean), mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertEquals(List.of("obs-clean", "obs-with-failed"), normalizedIds(result));
        assertEquals(List.of("obs-clean", "obs-with-failed"), result.conflictReferences());
        NormalizedFactObservation failedObservation = result.normalizedObservations().stream()
                .filter(item -> "obs-with-failed".equals(item.evidenceObservationId()))
                .findFirst()
                .orElseThrow();
        NormalizedFactObservation cleanObservation = result.normalizedObservations().stream()
                .filter(item -> "obs-clean".equals(item.evidenceObservationId()))
                .findFirst()
                .orElseThrow();
        assertEquals(List.of("check-1", "check-2"), failedObservation.supportingCheckIds());
        assertEquals("check-1", failedObservation.factObservation().verification().orElseThrow().check());
        assertEquals(List.of("check-1"), cleanObservation.supportingCheckIds());
        assertEquals(KnowledgeState.CONFLICTING, failedObservation.factObservation().knowledgeState());
        assertEquals(KnowledgeState.CONFLICTING, cleanObservation.factObservation().knowledgeState());
        assertTrue(failedObservation.factObservation().value().isEmpty());
        assertTrue(cleanObservation.factObservation().value().isEmpty());
    }

    @Test
    void unresolvedObservationsWithConflictingKnownValuesBlockWithoutWinner() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation first = observation("obs-1", "value-1");
        EvidenceObservation second = observation("obs-2", "value-2");
        Map<KnowledgeState, NormalizationStatus> expectedStatuses = Map.of(
                KnowledgeState.NOT_PROVIDED, NormalizationStatus.INSUFFICIENT_PROVENANCE,
                KnowledgeState.INCOMPLETE, NormalizationStatus.INSUFFICIENT_PROVENANCE,
                KnowledgeState.UNAVAILABLE, NormalizationStatus.INSUFFICIENT_PROVENANCE,
                KnowledgeState.STALE, NormalizationStatus.INSUFFICIENT_PROVENANCE,
                KnowledgeState.NOT_APPLICABLE, NormalizationStatus.MANUAL_REVIEW_REQUIRED);

        for (Map.Entry<KnowledgeState, NormalizationStatus> entry : expectedStatuses.entrySet()) {
            EvidenceToFactMapping unresolvedMapping = mappingConvertingStates(Map.of("obs-3", entry.getKey()));
            EvidenceObservation unresolved = observation("obs-3", "value-3");
            NormalizationResult result = normalize(List.of(first, second, unresolved), unresolvedMapping, context);

            assertEquals(entry.getValue(), result.status(), entry.getKey().name());
            assertFalse(result.safeForFactResolution(), entry.getKey().name());
            assertTrue(result.normalizedObservations().isEmpty(), entry.getKey().name());
            assertTrue(result.conflictReferences().isEmpty(), entry.getKey().name());
            assertEquals(List.of("obs-1", "obs-2", "obs-3"), result.evidenceReferences(), entry.getKey().name());
        }
    }

    @Test
    void conflictingKnownValuesWithUnavailableEvidenceOrFailedCheckBlockWithoutWinner() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation first = observation("obs-1", "value-1");

        EvidenceObservation unavailable = observation(
                "obs-2",
                "value-2",
                "subject-1",
                BASE,
                List.of(verifiedCheck("check-1")),
                List.of(),
                simpleProvenance("obs-2"),
                ProvenanceAssessment.notAssessed(),
                unavailableAvailability(),
                List.of());
        assertBlockedWithoutConflict(normalize(List.of(first, unavailable), mapping, context),
                List.of("obs-1", "obs-2"));

        for (EvidenceCheckStatus failedCheckStatus : List.of(
                EvidenceCheckStatus.PENDING,
                EvidenceCheckStatus.FAILED_FOR_CHECK)) {
            EvidenceObservation failed = observation(
                    "obs-3",
                    "value-3",
                    "subject-1",
                    BASE,
                    List.of(check("check-1", failedCheckStatus)),
                    List.of(),
                    simpleProvenance("obs-3"),
                    ProvenanceAssessment.notAssessed(),
                    receivedAvailability(),
                    List.of());
            assertBlockedWithoutConflict(normalize(List.of(first, failed), mapping, context),
                    List.of("obs-1", "obs-3"));
        }
    }

    @Test
    void conflictingKnownValuesWithIncompleteProvenanceAndProvenanceRequirementBlockWithoutWinner() {
        EvidenceToFactMapping mapping = mappingRequiringProvenance();
        NormalizationContext context = context();
        EvidenceObservation complete = observation(
                "obs-1",
                "value-1",
                "subject-1",
                BASE,
                List.of(verifiedCheck("check-1")),
                List.of(),
                simpleProvenance("obs-1"),
                completeExternalProvenance("obs-1"),
                receivedAvailability(),
                List.of());
        EvidenceObservation incomplete = observation(
                "obs-2",
                "value-2",
                "subject-1",
                BASE,
                List.of(verifiedCheck("check-1")),
                List.of(),
                simpleProvenance("obs-2"),
                ProvenanceAssessment.notAssessed(),
                receivedAvailability(),
                List.of());

        NormalizationResult result = normalize(List.of(complete, incomplete), mapping, context);

        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertTrue(result.normalizedObservations().isEmpty());
        assertTrue(result.conflictReferences().isEmpty());
        assertEquals(List.of("obs-1", "obs-2"), result.evidenceReferences());
    }

    @Test
    void duplicateObservationIdentifiersWithDifferentValuesRemainTwoNormalizedObservations() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation first = observation("dup", "value-1");
        EvidenceObservation second = observation("dup", "value-2");

        NormalizationResult result = normalize(List.of(first, second), mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertEquals(2, result.normalizedObservations().size());
        assertEquals(List.of("dup", "dup"), normalizedIds(result));
        assertEquals(List.of("dup"), result.conflictReferences());
        assertEquals(List.of("dup"), result.evidenceReferences());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
            assertEquals(List.of("dup"), normalized.supportingEvidenceObservationIds());
            assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
        }
    }

    @Test
    void nullObservationIsReportedAsInvalidEvidenceAndIsNotIgnored() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation valid = observation("obs-1", "value-1");

        NormalizationResult result = normalize(Arrays.asList(valid, null), mapping, context);

        assertEquals(NormalizationStatus.INVALID_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertTrue(result.normalizedObservations().isEmpty());
        assertTrue(result.reasonCodes().contains("INVALID_EVIDENCE"));
        assertEquals(List.of("obs-1"), result.evidenceReferences());
    }

    @Test
    void singleObservationProducesKnownFactWithoutConflictReferences() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation observation = observation("obs-1", "value-1");

        NormalizationResult result = normalize(List.of(observation), mapping, context);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.safeForFactResolution());
        assertEquals(List.of("obs-1"), normalizedIds(result));
        assertTrue(result.conflictReferences().isEmpty());
        assertEquals(1, result.normalizedObservations().size());
        NormalizedFactObservation normalized = result.normalizedObservations().get(0);
        assertEquals(KnowledgeState.KNOWN, normalized.factObservation().knowledgeState());
        assertEquals("value-1", normalized.factObservation().value().orElseThrow());
        assertEquals(List.of("obs-1"), normalized.supportingEvidenceObservationIds());
        assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
    }

    @Test
    void largeConflictingCollectionRetainsEveryObservationAndReference() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        List<EvidenceObservation> observations = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (int index = 0; index < 25; index++) {
            String id = String.format("obs-%02d", index);
            ids.add(id);
            observations.add(observation(id, "value-" + (index % 3)));
        }

        NormalizationResult result = normalize(observations, mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertEquals(ids, normalizedIds(result));
        assertEquals(ids, result.conflictReferences());
        assertEquals(ids, result.evidenceReferences());
        assertEquals(26, result.sourceReferences().size());
        assertTrue(result.sourceReferences().containsAll(ids.stream()
                .map(id -> "locator-" + id)
                .toList()));
        assertTrue(result.sourceReferences().contains("src-check-1"));
        assertEquals(25, result.normalizedObservations().size());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.supportingEvidenceObservationIds());
            assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
        }
    }

    @Test
    void normalizationDoesNotMutateInputsOrPreviouslyReturnedResults() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        List<EvidenceObservation> observations = new ArrayList<>(List.of(
                observation("obs-3", "value-3"),
                observation("obs-1", "value-1"),
                observation("obs-2", "value-2")));
        List<EvidenceObservation> observationSnapshot = new ArrayList<>(observations);
        String mappingId = mapping.mappingId();
        String mappingVersion = mapping.mappingVersion();
        Set<EvidenceDimension> allowedDimensions = Set.copyOf(mapping.allowedDimensions());
        LocalDate effectiveFrom = mapping.effectiveFrom();
        LocalDate effectiveTo = mapping.effectiveTo();
        MappingLifecycle lifecycle = mapping.lifecycle();
        MappingRelease release = mapping.release();
        LocalDate assessmentDate = context.assessmentDate();
        Instant observationCutoff = context.observationCutoff();
        String jurisdiction = context.jurisdiction();
        String scope = context.scope();
        String normalizerVersion = context.normalizerVersion();
        Optional<String> pinnedMappingVersion = context.pinnedMappingVersion();
        Optional<String> pinnedReleaseReference = context.pinnedReleaseReference();
        Optional<String> assessmentReference = context.assessmentReference();

        NormalizationResult previous = normalize(observations, mapping, context);
        String previousStatus = previous.status().name();
        List<String> previousConflictReferences = List.copyOf(previous.conflictReferences());
        List<String> previousEvidenceReferences = List.copyOf(previous.evidenceReferences());
        List<String> previousNormalizedIds = previous.normalizedObservations().stream()
                .map(NormalizedFactObservation::evidenceObservationId)
                .toList();

        normalize(observations, mapping, context);
        normalize(List.of(
                observation("obs-2", "value-2"),
                observation("obs-1", "value-1"),
                observation("obs-3", "value-3")), mapping, context);

        assertEquals(observationSnapshot, observations);
        assertEquals(List.of("obs-3", "obs-1", "obs-2"), observations.stream()
                .map(item -> item.id().value())
                .toList());
        assertEquals(mappingId, mapping.mappingId());
        assertEquals(mappingVersion, mapping.mappingVersion());
        assertEquals(allowedDimensions, mapping.allowedDimensions());
        assertEquals(effectiveFrom, mapping.effectiveFrom());
        assertEquals(effectiveTo, mapping.effectiveTo());
        assertEquals(lifecycle, mapping.lifecycle());
        assertEquals(release, mapping.release());
        assertEquals(assessmentDate, context.assessmentDate());
        assertEquals(observationCutoff, context.observationCutoff());
        assertEquals(jurisdiction, context.jurisdiction());
        assertEquals(scope, context.scope());
        assertEquals(normalizerVersion, context.normalizerVersion());
        assertEquals(pinnedMappingVersion, context.pinnedMappingVersion());
        assertEquals(pinnedReleaseReference, context.pinnedReleaseReference());
        assertEquals(assessmentReference, context.assessmentReference());
        assertEquals(previousStatus, previous.status().name());
        assertEquals(previousConflictReferences, previous.conflictReferences());
        assertEquals(previousEvidenceReferences, previous.evidenceReferences());
        assertEquals(previousNormalizedIds, previous.normalizedObservations().stream()
                .map(NormalizedFactObservation::evidenceObservationId)
                .toList());
        assertEquals(previous, normalize(observations, mapping, context));
    }

    @Test
    void laterNormalizationDoesNotRewriteHistoricalConflictResult() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation first = observation("obs-1", "value-1");
        EvidenceObservation second = observation("obs-2", "value-2");

        NormalizationResult historical = normalize(List.of(first, second), mapping, context);
        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, historical.status());
        assertEquals(List.of("obs-1", "obs-2"), historical.conflictReferences());
        assertEquals(List.of("obs-1", "obs-2"), normalizedIds(historical));

        EvidenceObservation correction = observation("obs-3", "value-3");
        NormalizationResult current = normalize(List.of(first, second, correction), mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, historical.status());
        assertEquals(List.of("obs-1", "obs-2"), historical.conflictReferences());
        assertEquals(List.of("obs-1", "obs-2"), normalizedIds(historical));
        for (NormalizedFactObservation normalized : historical.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
        }
        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, current.status());
        assertEquals(3, current.normalizedObservations().size());
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), normalizedIds(current));
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), current.conflictReferences());
    }

    @Test
    void supersedingEvidenceDoesNotRemovePredecessorOrRewriteHistoricalResult() {
        EvidenceToFactMapping mapping = mapping();
        NormalizationContext context = context();
        EvidenceObservation first = observation("obs-1", "value-1");
        EvidenceObservation second = observation("obs-2", "value-2");

        NormalizationResult historical = normalize(List.of(first, second), mapping, context);
        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, historical.status());
        assertEquals(List.of("obs-1", "obs-2"), historical.conflictReferences());

        EvidenceSupersession supersession = new EvidenceSupersession(
                "rel-3",
                new EvidenceObservationId("obs-2"),
                SupersessionStatus.RECORDED,
                CorrectionCategory.CORRECTED_ITEM,
                Optional.of("corrected value"),
                Instant.parse("2026-02-01T00:00:00Z"),
                Optional.of("actor-1"));
        EvidenceObservation successor = observation(
                "obs-3",
                "value-3",
                "subject-1",
                BASE,
                List.of(verifiedCheck("check-1")),
                List.of(),
                simpleProvenance("obs-3"),
                ProvenanceAssessment.notAssessed(),
                receivedAvailability(),
                List.of(supersession));

        NormalizationResult current = normalize(List.of(first, second, successor), mapping, context);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, historical.status());
        assertEquals(List.of("obs-1", "obs-2"), historical.conflictReferences());
        assertEquals(2, historical.normalizedObservations().size());
        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, current.status());
        assertEquals(3, current.normalizedObservations().size());
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), normalizedIds(current));
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), current.conflictReferences());
        assertTrue(current.normalizedObservations().stream()
                .anyMatch(item -> "obs-2".equals(item.evidenceObservationId())));
        for (NormalizedFactObservation normalized : current.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
        }
    }

    private static void assertBlockedWithoutConflict(
            NormalizationResult result,
            List<String> evidenceReferences) {
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, result.status());
        assertFalse(result.safeForFactResolution());
        assertTrue(result.normalizedObservations().isEmpty());
        assertTrue(result.conflictReferences().isEmpty());
        assertEquals(evidenceReferences, result.evidenceReferences());
    }

    private static EvidenceToFactMapping mappingRequiringProvenance() {
        return new EvidenceToFactMapping(
                "mapping-1",
                "mapping-v1",
                "land-route",
                Set.of("check-1"),
                EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false,
                true,
                null,
                false,
                Optional.empty(),
                false,
                false,
                FactKey.LAND_RECORD,
                FactObservation.ObservationDimension.SUBSTANTIVE,
                (observation, mappedMapping, ctx) -> new EvidenceToFactMapping.ConvertedFact(
                        KnowledgeState.KNOWN,
                        Optional.of(observation.claimOrFactConcept())),
                "scope",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                MappingLifecycle.ACTIVE,
                "approval-1",
                LocalDate.of(2026, 1, 1),
                new MappingRelease("release-1", "release-v1"),
                true,
                Optional.empty(),
                Optional.empty());
    }

    private static NormalizationResult normalize(
            List<EvidenceObservation> observations,
            EvidenceToFactMapping mapping,
            NormalizationContext context) {
        return new EvidenceToFactNormalizer()
                .normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                        observations,
                        Set.of(FactKey.LAND_RECORD),
                        context,
                        List.of(mapping)))
                .get(0);
    }

    private static List<String> normalizedIds(NormalizationResult result) {
        return result.normalizedObservations().stream()
                .map(NormalizedFactObservation::evidenceObservationId)
                .toList();
    }

    private static EvidenceToFactMapping mapping() {
        return mappingWithConverter((observation, mappedMapping, ctx) ->
                new EvidenceToFactMapping.ConvertedFact(
                        KnowledgeState.KNOWN,
                        Optional.of(observation.claimOrFactConcept())));
    }

    private static EvidenceToFactMapping mappingWithConverter(
            EvidenceToFactMapping.EvidenceToFactConversion converter) {
        return new EvidenceToFactMapping(
                "mapping-1",
                "mapping-v1",
                "land-route",
                Set.of("check-1"),
                EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false,
                false,
                null,
                false,
                Optional.empty(),
                false,
                false,
                FactKey.LAND_RECORD,
                FactObservation.ObservationDimension.SUBSTANTIVE,
                converter,
                "scope",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                MappingLifecycle.ACTIVE,
                "approval-1",
                LocalDate.of(2026, 1, 1),
                new MappingRelease("release-1", "release-v1"),
                true,
                Optional.empty(),
                Optional.empty());
    }

    private static EvidenceToFactMapping mappingConvertingStates(Map<String, KnowledgeState> states) {
        return mappingWithConverter((observation, mappedMapping, ctx) -> {
            KnowledgeState state = states.getOrDefault(observation.id().value(), KnowledgeState.KNOWN);
            Optional<Object> value = state == KnowledgeState.KNOWN
                    ? Optional.of(observation.claimOrFactConcept())
                    : Optional.empty();
            return new EvidenceToFactMapping.ConvertedFact(state, value);
        });
    }

    private static EvidenceObservation observation(String id, String claim) {
        return observation(id, claim, "subject-1", BASE);
    }

    private static EvidenceObservation observation(String id, String claim, Instant observedAt) {
        return observation(id, claim, "subject-1", observedAt);
    }

    private static EvidenceObservation observation(String id, String claim, String subject, Instant observedAt) {
        return observation(
                id,
                claim,
                subject,
                observedAt,
                List.of(verifiedCheck("check-1")),
                List.of(),
                simpleProvenance(id),
                ProvenanceAssessment.notAssessed(),
                receivedAvailability(),
                List.of());
    }

    private static EvidenceObservation observation(
            String id,
            String claim,
            String subject,
            Instant observedAt,
            List<ScopedEvidenceCheck> checks,
            List<FreshnessAssessment> freshness,
            EvidenceProvenance provenance,
            ProvenanceAssessment provenanceAssessment,
            EvidenceAvailabilityAssessment availability,
            List<EvidenceSupersession> supersessions) {
        return new EvidenceObservation(
                new EvidenceObservationId(id),
                new EvidenceSubjectReference(subject),
                new VersionReference("evidence", "v1"),
                claim,
                EvidenceDimension.SUBSTANTIVE,
                ObservationContext.notSupplied(),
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
                provenanceAssessment,
                observedAt,
                Optional.of(Instant.parse("2026-01-01T00:00:00Z")),
                Optional.of(END),
                supersessions);
    }

    private static ScopedEvidenceCheck verifiedCheck(String checkId) {
        return check(checkId, EvidenceCheckStatus.VERIFIED_FOR_CHECK);
    }

    private static ScopedEvidenceCheck failedCheck(String checkId, EvidenceCheckStatus status) {
        return check(checkId, status);
    }

    private static ScopedEvidenceCheck check(String checkId, EvidenceCheckStatus status) {
        return new ScopedEvidenceCheck(
                new EvidenceCheckId(checkId),
                EvidenceCheckType.SOURCE_ATTRIBUTION,
                status,
                new EvidenceSubjectReference("subject-1"),
                "scope",
                BASE,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                List.of(new VersionReference("src-" + checkId, "v1")));
    }

    private static EvidenceProvenance simpleProvenance(String id) {
        return simpleProvenance(id, "locator-" + id);
    }

    private static EvidenceProvenance simpleProvenance(String id, String locator) {
        return new EvidenceProvenance(
                Optional.empty(),
                Optional.of(BASE),
                Optional.of(BASE),
                Optional.empty(),
                Optional.empty(),
                Optional.of(locator),
                Optional.empty(),
                Optional.empty());
    }

    private static ProvenanceAssessment completeExternalProvenance(String id) {
        return ProvenanceAssessment.externalAssertion(
                ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE,
                new VersionReference("route-requirements", "v1"),
                "assessment-external-" + id,
                BASE,
                Set.of(ProvenanceElement.SOURCE_LOCATOR),
                Set.of(),
                Optional.empty());
    }

    private static EvidenceAvailabilityAssessment unavailableAvailability() {
        return new EvidenceAvailabilityAssessment(
                EvidenceAvailability.SOURCE_UNAVAILABLE,
                Optional.empty(),
                Optional.of(new VersionReference("route-1", "v1")),
                BASE,
                Optional.empty());
    }

    private static EvidenceAvailabilityAssessment receivedAvailability() {
        return new EvidenceAvailabilityAssessment(
                EvidenceAvailability.RECEIVED,
                Optional.of(new VersionReference("evidence", "v1")),
                Optional.empty(),
                BASE,
                Optional.empty());
    }

    private static NormalizationContext context() {
        return new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                BASE,
                "KA",
                "scope",
                "normalizer-v1",
                Optional.of("mapping-v1"),
                Optional.of("release-1"),
                Optional.of("assessment-1"));
    }
}