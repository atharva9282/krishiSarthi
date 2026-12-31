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
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ObservationContext;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ScopedEvidenceCheck;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizationDeterminismTest {

    @Test
    void repeatedNormalizationOfIdenticalInputsIsEquivalent() {
        EvidenceToFactMapping mapping = activeMapping();
        NormalizationContext context = defaultContext();
        EvidenceObservation observation = observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1");

        List<NormalizationResult> first = normalize(List.of(observation), List.of(mapping), context);
        List<NormalizationResult> second = normalize(List.of(observation), List.of(mapping), context);
        List<NormalizationResult> third = normalize(
                List.of(observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1")),
                List.of(mapping),
                context);

        assertEquals(first, second);
        assertEquals(second, third);
        assertEquals(1, first.size());
        assertEquals(NormalizationStatus.SUCCESS, first.get(0).status());
        assertTrue(first.get(0).safeForFactResolution());
    }

    @Test
    void repeatedNormalizationUsingTheSameRequestIsStable() {
        EvidenceToFactMapping mapping = activeMapping();
        NormalizationContext context = defaultContext();
        EvidenceToFactNormalizer.NormalizationRequest request = new EvidenceToFactNormalizer.NormalizationRequest(
                List.of(observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1")),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));

        EvidenceToFactNormalizer normalizer = new EvidenceToFactNormalizer();
        List<NormalizationResult> first = normalizer.normalize(request);
        List<NormalizationResult> second = normalizer.normalize(request);
        List<NormalizationResult> third = normalizer.normalize(request);

        assertEquals(first, second);
        assertEquals(second, third);
    }

    @Test
    void normalizedObservationOrderIsStableAndIndependentOfInputOrder() {
        EvidenceToFactMapping mapping = activeMapping();
        NormalizationContext context = defaultContext();
        List<EvidenceObservation> forward = List.of(
                observation("obs-3", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-2", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1"));
        List<EvidenceObservation> reversed = List.of(
                observation("obs-2", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-3", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1"));

        List<NormalizationResult> forwardResult = normalize(forward, List.of(mapping), context);
        List<NormalizationResult> reversedResult = normalize(reversed, List.of(mapping), context);

        assertEquals(forwardResult, reversedResult);
        assertEquals(NormalizationStatus.SUCCESS, forwardResult.get(0).status());
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), normalizedIds(forwardResult.get(0)));
        assertTrue(forwardResult.get(0).safeForFactResolution());
    }

    @Test
    void conflictingResultOrderAndReferencesAreStableAndSorted() {
        EvidenceToFactMapping mapping = activeMapping();
        NormalizationContext context = defaultContext();
        List<EvidenceObservation> forward = List.of(
                observation("obs-3", "value-3", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-1", "value-1", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-2", "value-2", EvidenceDimension.SUBSTANTIVE, "check-1"));
        List<EvidenceObservation> reversed = List.of(
                observation("obs-2", "value-2", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-1", "value-1", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-3", "value-3", EvidenceDimension.SUBSTANTIVE, "check-1"));

        List<NormalizationResult> forwardResult = normalize(forward, List.of(mapping), context);
        List<NormalizationResult> reversedResult = normalize(reversed, List.of(mapping), context);

        assertEquals(forwardResult, reversedResult);
        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, forwardResult.get(0).status());
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), normalizedIds(forwardResult.get(0)));
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), forwardResult.get(0).conflictReferences());
        assertFalse(forwardResult.get(0).safeForFactResolution());
    }

    @Test
    void evidenceAndCheckReferencesAreSortedAndDeduplicated() {
        EvidenceToFactMapping mapping = activeMapping();
        NormalizationContext context = defaultContext();
        List<EvidenceObservation> observations = List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-2", "check-1"),
                observation("obs-2", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1"));

        List<NormalizationResult> results = normalize(observations, List.of(mapping), defaultContext());
        NormalizationResult result = results.get(0);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertEquals(
                List.of("locator-obs-1", "locator-obs-2", "src-check-1", "src-check-2"),
                result.sourceReferences());
        assertEquals(List.of("obs-1", "obs-2"), result.evidenceReferences());
        assertEquals(List.of("check-1", "check-2"), result.normalizedObservations().get(0).supportingCheckIds());
        assertEquals(List.of("check-1"), result.normalizedObservations().get(1).supportingCheckIds());
    }

    @Test
    void reasonCodesAreSortedAndDeduplicated() {
        EvidenceToFactMapping mapping = new EvidenceToFactMapping(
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
                (observation, mappedMapping, ctx) -> {
                    if ("obs-1".equals(observation.id().value())) {
                        throw new IllegalStateException("synthetic conversion failure");
                    }
                    return new EvidenceToFactMapping.ConvertedFact(
                            KnowledgeState.KNOWN,
                            Optional.of(observation.claimOrFactConcept()));
                },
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
        NormalizationContext context = defaultContext();
        List<EvidenceObservation> observations = List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-2", "land-record", EvidenceDimension.SUBSTANTIVE, "check-2"),
                observation("obs-3", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-4", "land-record", EvidenceDimension.SUBSTANTIVE, "check-2"));

        NormalizationResult result = normalize(observations, List.of(mapping), context).get(0);

        assertEquals(NormalizationStatus.BLOCKED, result.status());
        assertTrue(result.normalizedObservations().isEmpty());
        assertEquals(List.of("CONVERSION_FAILURE", "INSUFFICIENT_PROVENANCE"), result.reasonCodes());
        assertFalse(result.safeForFactResolution());
    }

    @Test
    void repeatedExecutionIsStableAcrossAWallClockInterval() throws InterruptedException {
        EvidenceToFactMapping mapping = activeMapping();
        NormalizationContext context = defaultContext();
        EvidenceObservation observation = observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1");

        List<NormalizationResult> first = normalize(List.of(observation), List.of(mapping), context);
        Thread.sleep(50);
        List<NormalizationResult> second = normalize(List.of(observation), List.of(mapping), context);

        assertEquals(first, second);
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"),
                first.get(0).normalizedObservations().get(0).factObservation().observedAt());
        assertEquals(LocalDate.of(2026, 1, 1),
                first.get(0).normalizedObservations().get(0).factObservation().validFrom().orElseThrow());
        assertEquals(LocalDate.of(2026, 12, 31),
                first.get(0).normalizedObservations().get(0).factObservation().validTo().orElseThrow());
    }

    @Test
    void normalizationDoesNotMutateInputs() {
        EvidenceToFactMapping mapping = activeMapping();
        NormalizationContext context = defaultContext();
        List<EvidenceObservation> observations = List.of(
                observation("obs-3", "value-3", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-1", "value-1", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-2", "value-2", EvidenceDimension.SUBSTANTIVE, "check-1"));
        List<EvidenceToFactMapping> mappings = new ArrayList<>(List.of(mapping));
        List<EvidenceObservation> observationSnapshot = new ArrayList<>(observations);
        List<EvidenceToFactMapping> mappingSnapshot = new ArrayList<>(mappings);

        NormalizationResult result = normalize(observations, mappings, context).get(0);

        assertEquals(observationSnapshot, observations);
        assertEquals(List.of("obs-3", "obs-1", "obs-2"), observationIds(observations));
        assertEquals(mappingSnapshot, mappings);
        assertEquals(result, normalize(List.of(
                observation("obs-2", "value-2", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-1", "value-1", EvidenceDimension.SUBSTANTIVE, "check-1"),
                observation("obs-3", "value-3", EvidenceDimension.SUBSTANTIVE, "check-1")),
                mappings,
                context).get(0));
    }

    @Test
    void equivalentMappingsAndContextsProduceEquivalentResults() {
        EvidenceToFactMapping firstMapping = activeMapping();
        EvidenceToFactMapping secondMapping = activeMapping();
        NormalizationContext firstContext = defaultContext();
        NormalizationContext secondContext = defaultContext();
        EvidenceObservation firstObservation = observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1");
        EvidenceObservation secondObservation = observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1");

        List<NormalizationResult> firstResult = normalize(List.of(firstObservation), List.of(firstMapping), firstContext);
        List<NormalizationResult> secondResult = normalize(List.of(secondObservation), List.of(secondMapping), secondContext);

        assertEquals(firstResult, secondResult);
        assertEquals(NormalizationStatus.SUCCESS, firstResult.get(0).status());
        assertTrue(firstResult.get(0).safeForFactResolution());
    }

    @Test
    void mappingVersionChangesAreReflected() {
        EvidenceToFactMapping firstMapping = activeMapping();
        EvidenceToFactMapping secondMapping = activeMapping("mapping-1", "mapping-v2", "release-1");
        NormalizationResult first = normalize(
                List.of(observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1")),
                List.of(firstMapping),
                defaultContext()).get(0);
        NormalizationResult second = normalize(
                List.of(observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1")),
                List.of(secondMapping),
                context("mapping-v2", "release-1", "KA")).get(0);
        NormalizationResult mismatched = normalize(
                List.of(observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1")),
                List.of(secondMapping),
                defaultContext()).get(0);

        assertEquals(NormalizationStatus.SUCCESS, first.status());
        assertEquals(NormalizationStatus.SUCCESS, second.status());
        assertEquals("mapping-v1", first.mappingVersion());
        assertEquals("mapping-v2", second.mappingVersion());
        assertNotEquals(first, second);
        assertEquals(NormalizationStatus.BLOCKED, mismatched.status());
        assertFalse(mismatched.safeForFactResolution());
    }

    @Test
    void releaseChangesAreReflected() {
        EvidenceToFactMapping firstMapping = activeMapping();
        EvidenceToFactMapping secondMapping = activeMapping("mapping-2", "mapping-v1", "release-2");
        NormalizationResult first = normalize(
                List.of(observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1")),
                List.of(firstMapping),
                defaultContext()).get(0);
        NormalizationResult second = normalize(
                List.of(observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1")),
                List.of(secondMapping),
                context("mapping-v1", "release-2", "KA")).get(0);
        NormalizationResult mismatched = normalize(
                List.of(observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1")),
                List.of(secondMapping),
                defaultContext()).get(0);

        assertEquals(NormalizationStatus.SUCCESS, first.status());
        assertEquals(NormalizationStatus.SUCCESS, second.status());
        assertEquals("release-1", first.releaseReference());
        assertEquals("release-2", second.releaseReference());
        assertNotEquals(first, second);
        assertEquals(NormalizationStatus.BLOCKED, mismatched.status());
        assertFalse(mismatched.safeForFactResolution());
    }

    @Test
    void contextChangesAreReflected() {
        EvidenceToFactMapping mapping = activeMapping("mapping-1", "mapping-v1", "release-1",
                FactObservation.ObservationDimension.SUBSTANTIVE,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false,
                "KA");
        EvidenceObservation observation = observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1");

        NormalizationResult outsideEffectivePeriod = normalize(
                List.of(observation),
                List.of(mapping),
                context(LocalDate.of(2027, 6, 1), "mapping-v1", "release-1", "KA")).get(0);
        NormalizationResult wrongJurisdiction = normalize(
                List.of(observation),
                List.of(mapping),
                context(LocalDate.of(2026, 1, 1), "mapping-v1", "release-1", "MH")).get(0);
        NormalizationResult differentNormalizerVersion = normalize(
                List.of(observation),
                List.of(mapping),
                new NormalizationContext(
                        LocalDate.of(2026, 1, 1),
                        Instant.parse("2026-01-01T00:00:00Z"),
                        "KA",
                        "scope",
                        "normalizer-v2",
                        Optional.of("mapping-v1"),
                        Optional.of("release-1"),
                        Optional.of("assessment-1"))).get(0);

        assertEquals(NormalizationStatus.BLOCKED, outsideEffectivePeriod.status());
        assertFalse(outsideEffectivePeriod.safeForFactResolution());
        assertEquals(NormalizationStatus.BLOCKED, wrongJurisdiction.status());
        assertFalse(wrongJurisdiction.safeForFactResolution());
        assertEquals(NormalizationStatus.SUCCESS, differentNormalizerVersion.status());
        assertEquals("normalizer-v2",
                differentNormalizerVersion.normalizedObservations().get(0).factObservation().normalizerVersion());
        assertNotEquals(normalize(List.of(observation), List.of(mapping), defaultContext()).get(0),
                differentNormalizerVersion);
    }

    @Test
    void duplicateObservationsArePreservedDeterministically() {
        EvidenceToFactMapping mapping = activeMapping();
        NormalizationContext context = defaultContext();
        EvidenceObservation observation = observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE, "check-1");

        List<NormalizationResult> first = normalize(List.of(observation, observation), List.of(mapping), context);
        List<NormalizationResult> second = normalize(List.of(observation, observation), List.of(mapping), context);

        assertEquals(first, second);
        assertEquals(NormalizationStatus.SUCCESS, first.get(0).status());
        assertEquals(2, first.get(0).normalizedObservations().size());
        assertEquals(List.of("obs-1", "obs-1"), normalizedIds(first.get(0)));
        assertTrue(first.get(0).safeForFactResolution());
    }

    private static List<NormalizationResult> normalize(
            List<EvidenceObservation> observations,
            List<EvidenceToFactMapping> mappings,
            NormalizationContext context) {
        return new EvidenceToFactNormalizer().normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                observations,
                Set.of(FactKey.LAND_RECORD),
                context,
                mappings));
    }

    private static NormalizationContext defaultContext() {
        return context(LocalDate.of(2026, 1, 1), "mapping-v1", "release-1", "KA");
    }

    private static NormalizationContext context(
            String mappingVersion,
            String releaseReference,
            String jurisdiction) {
        return context(LocalDate.of(2026, 1, 1), mappingVersion, releaseReference, jurisdiction);
    }

    private static NormalizationContext context(
            LocalDate assessmentDate,
            String mappingVersion,
            String releaseReference,
            String jurisdiction) {
        return new NormalizationContext(
                assessmentDate,
                Instant.parse("2026-01-01T00:00:00Z"),
                jurisdiction,
                "scope",
                "normalizer-v1",
                Optional.of(mappingVersion),
                Optional.of(releaseReference),
                Optional.of("assessment-1"));
    }

    private static EvidenceToFactMapping activeMapping() {
        return activeMapping("mapping-1", "mapping-v1", "release-1");
    }

    private static EvidenceToFactMapping activeMapping(
            String mappingId,
            String mappingVersion,
            String releaseReference) {
        return activeMapping(
                mappingId,
                mappingVersion,
                releaseReference,
                FactObservation.ObservationDimension.SUBSTANTIVE,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false,
                null);
    }

    private static EvidenceToFactMapping activeMapping(
            String mappingId,
            String mappingVersion,
            String releaseReference,
            FactObservation.ObservationDimension outputDimension,
            Set<EvidenceDimension> allowedDimensions,
            boolean requiresProvenance,
            String requiredJurisdiction) {
        return new EvidenceToFactMapping(
                mappingId,
                mappingVersion,
                "land-route",
                Set.of("check-1"),
                EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                allowedDimensions,
                false,
                requiresProvenance,
                null,
                requiredJurisdiction != null,
                Optional.ofNullable(requiredJurisdiction),
                false,
                false,
                FactKey.LAND_RECORD,
                outputDimension,
                (observation, mapping, ctx) -> new EvidenceToFactMapping.ConvertedFact(
                        KnowledgeState.KNOWN,
                        Optional.of(observation.claimOrFactConcept())),
                "scope",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                MappingLifecycle.ACTIVE,
                "approval-1",
                LocalDate.of(2026, 1, 1),
                new MappingRelease(releaseReference, "release-v-" + mappingVersion),
                true,
                Optional.empty(),
                Optional.empty());
    }

    private static EvidenceObservation observation(
            String id,
            String claim,
            EvidenceDimension dimension,
            String... checkIds) {
        List<ScopedEvidenceCheck> checks = new ArrayList<>();
        for (String checkId : checkIds) {
            checks.add(new ScopedEvidenceCheck(
                    new EvidenceCheckId(checkId),
                    EvidenceCheckType.SOURCE_ATTRIBUTION,
                    EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                    new EvidenceSubjectReference("subject-1"),
                    "scope",
                    Instant.parse("2026-01-01T00:00:00Z"),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    List.of(new VersionReference("src-" + checkId, "v1"))));
        }
        return new EvidenceObservation(
                new EvidenceObservationId(id),
                new EvidenceSubjectReference("subject-1"),
                new VersionReference("evidence", "v1"),
                claim,
                dimension,
                ObservationContext.notSupplied(),
                new EvidenceAvailabilityAssessment(
                        EvidenceAvailability.RECEIVED,
                        Optional.of(new VersionReference("evidence", "v1")),
                        Optional.empty(),
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Optional.empty()),
                new AttributionAssessment(
                        AttributionStatus.NOT_ASSESSED,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty()),
                checks,
                List.of(),
                new EvidenceProvenance(
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of(Instant.parse("2026-01-01T00:00:00Z")),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of("locator-" + id),
                        Optional.empty(),
                        Optional.empty()),
                ProvenanceAssessment.notAssessed(),
                Instant.parse("2026-01-01T00:00:00Z"),
                Optional.of(Instant.parse("2026-01-01T00:00:00Z")),
                Optional.of(Instant.parse("2026-12-31T23:59:59Z")),
                List.of());
    }

    private static List<String> normalizedIds(NormalizationResult result) {
        return result.normalizedObservations().stream()
                .map(NormalizedFactObservation::evidenceObservationId)
                .toList();
    }

    private static List<String> observationIds(List<EvidenceObservation> observations) {
        return observations.stream()
                .map(observation -> observation.id().value())
                .toList();
    }
}