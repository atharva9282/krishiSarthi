package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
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
import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizationResultTest {

    @Test
    void preservesEveryComponentForSuccessfulResult() {
        NormalizedFactObservation observation = knownObservation();
        NormalizationResult result = result(
                NormalizationStatus.SUCCESS,
                List.of(observation),
                List.of("MAPPING_APPLIED", "VALUE_CONVERTED"),
                List.of("Q1"),
                "mapping-v1",
                "release-1",
                List.of("src-1", "src-2"),
                List.of("ev-1"),
                List.of("obs-2"),
                true);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertEquals(FactKey.LAND_RECORD, result.factKey());
        assertEquals(List.of(observation), result.normalizedObservations());
        assertSame(observation, result.normalizedObservations().get(0));
        assertEquals(List.of("MAPPING_APPLIED", "VALUE_CONVERTED"), result.reasonCodes());
        assertEquals(List.of("Q1"), result.unresolvedQuestions());
        assertEquals("mapping-v1", result.mappingVersion());
        assertEquals("release-1", result.releaseReference());
        assertEquals(List.of("src-1", "src-2"), result.sourceReferences());
        assertEquals(List.of("ev-1"), result.evidenceReferences());
        assertEquals(List.of("obs-2"), result.conflictReferences());
        assertTrue(result.safeForFactResolution());
        assertEquals("mapping-1", observation.mappingId());
        assertEquals("mapping-v1", observation.mappingVersion());
    }

    @Test
    void preservesConflictingResultWithObservationsAndConflictReferences() {
        NormalizedFactObservation first = knownObservation("mapping-1", "mapping-v1");
        NormalizedFactObservation second = knownObservation("mapping-2", "mapping-v2");
        NormalizationResult result = result(
                NormalizationStatus.CONFLICTING_EVIDENCE,
                List.of(first, second),
                List.of("CONFLICTING_EVIDENCE"),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of("src-1", "src-2"),
                List.of("ev-1", "ev-2"),
                List.of("obs-1", "obs-2"),
                false);

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertEquals(List.of(first, second), result.normalizedObservations());
        assertEquals(List.of("CONFLICTING_EVIDENCE"), result.reasonCodes());
        assertTrue(result.unresolvedQuestions().isEmpty());
        assertEquals("mapping-v1", result.mappingVersion());
        assertEquals("release-1", result.releaseReference());
        assertEquals(List.of("src-1", "src-2"), result.sourceReferences());
        assertEquals(List.of("ev-1", "ev-2"), result.evidenceReferences());
        assertEquals(List.of("obs-1", "obs-2"), result.conflictReferences());
        assertFalse(result.safeForFactResolution());
        assertEquals("mapping-1", first.mappingId());
        assertEquals("mapping-2", second.mappingId());
    }

    @Test
    void preservesEveryNonSuccessNormalizationStatus() {
        for (NormalizationStatus status : NormalizationStatus.values()) {
            if (status == NormalizationStatus.SUCCESS) {
                continue;
            }
            NormalizationResult result = emptyResult(status);
            assertEquals(status, result.status());
            assertTrue(result.normalizedObservations().isEmpty());
            assertTrue(result.reasonCodes().isEmpty());
            assertTrue(result.unresolvedQuestions().isEmpty());
            assertFalse(result.safeForFactResolution());
        }
    }

    @Test
    void preservesEmptyUnsuccessfulResultAndMappingReferences() {
        NormalizationResult result = emptyResult(NormalizationStatus.MISSING_MAPPING);

        assertEquals(NormalizationStatus.MISSING_MAPPING, result.status());
        assertEquals(FactKey.LAND_RECORD, result.factKey());
        assertTrue(result.normalizedObservations().isEmpty());
        assertTrue(result.reasonCodes().isEmpty());
        assertTrue(result.unresolvedQuestions().isEmpty());
        assertTrue(result.sourceReferences().isEmpty());
        assertTrue(result.evidenceReferences().isEmpty());
        assertTrue(result.conflictReferences().isEmpty());
        assertEquals("mapping-v1", result.mappingVersion());
        assertEquals("release-1", result.releaseReference());
        assertFalse(result.safeForFactResolution());
    }

    @Test
    void preservesIncompleteResultWithObservationAndUnresolvedQuestion() {
        NormalizedFactObservation incomplete = normalizedFactObservation(
                KnowledgeState.INCOMPLETE, Optional.empty(), "mapping-1", "mapping-v1");
        NormalizationResult result = result(
                NormalizationStatus.PARTIAL_NORMALIZATION,
                List.of(incomplete),
                List.of("PARTIAL_NORMALIZATION"),
                List.of("Awaiting source confirmation"),
                "mapping-v1",
                "release-1",
                List.of("src-1"),
                List.of("ev-1"),
                List.of(),
                false);

        assertEquals(NormalizationStatus.PARTIAL_NORMALIZATION, result.status());
        assertEquals(List.of(incomplete), result.normalizedObservations());
        assertEquals(KnowledgeState.INCOMPLETE, result.normalizedObservations().get(0).factObservation().knowledgeState());
        assertTrue(result.normalizedObservations().get(0).factObservation().value().isEmpty());
        assertEquals(List.of("PARTIAL_NORMALIZATION"), result.reasonCodes());
        assertEquals(List.of("Awaiting source confirmation"), result.unresolvedQuestions());
        assertEquals("mapping-v1", result.mappingVersion());
        assertEquals("release-1", result.releaseReference());
        assertFalse(result.safeForFactResolution());
    }

    @Test
    void rejectsNullStatusAndFactKey() {
        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                null,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of(),
                List.of(),
                List.of(),
                false));

        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                null,
                List.of(),
                List.of(),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of(),
                List.of(),
                List.of(),
                false));
    }

    @Test
    void rejectsNullListComponents() {
        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                null,
                List.of(),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of(),
                List.of(),
                List.of(),
                false));

        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                null,
                List.of(),
                "mapping-v1",
                "release-1",
                List.of(),
                List.of(),
                List.of(),
                false));

        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                null,
                "mapping-v1",
                "release-1",
                List.of(),
                List.of(),
                List.of(),
                false));

        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                List.of(),
                "mapping-v1",
                "release-1",
                null,
                List.of(),
                List.of(),
                false));

        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of(),
                null,
                List.of(),
                false));

        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of(),
                List.of(),
                null,
                false));
    }

    @Test
    void rejectsNullElementsInLists() {
        List<String> nullReason = new ArrayList<>();
        nullReason.add(null);
        List<String> nullQuestion = new ArrayList<>();
        nullQuestion.add(null);
        List<String> nullSource = new ArrayList<>();
        nullSource.add(null);
        List<String> nullEvidence = new ArrayList<>();
        nullEvidence.add(null);
        List<String> nullConflict = new ArrayList<>();
        nullConflict.add(null);
        List<NormalizedFactObservation> nullObservation = new ArrayList<>();
        nullObservation.add(null);

        assertThrows(NullPointerException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                nullObservation,
                List.of(),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of(),
                List.of(),
                List.of(),
                false));

        assertThrows(NullPointerException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                nullReason,
                List.of(),
                "mapping-v1",
                "release-1",
                List.of(),
                List.of(),
                List.of(),
                false));

        assertThrows(NullPointerException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                nullQuestion,
                "mapping-v1",
                "release-1",
                List.of(),
                List.of(),
                List.of(),
                false));

        assertThrows(NullPointerException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                List.of(),
                "mapping-v1",
                "release-1",
                nullSource,
                List.of(),
                List.of(),
                false));

        assertThrows(NullPointerException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of(),
                nullEvidence,
                List.of(),
                false));

        assertThrows(NullPointerException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of(),
                List.of(),
                nullConflict,
                false));
    }

    @Test
    void rejectsBlankOrNullMappingVersionAndReleaseReference() {
        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                List.of(),
                "",
                "release-1",
                List.of(),
                List.of(),
                List.of(),
                false));

        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                List.of(),
                null,
                "release-1",
                List.of(),
                List.of(),
                List.of(),
                false));

        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                List.of(),
                "mapping-v1",
                "   ",
                List.of(),
                List.of(),
                List.of(),
                false));

        assertThrows(IllegalArgumentException.class, () -> new NormalizationResult(
                NormalizationStatus.SUCCESS,
                FactKey.LAND_RECORD,
                List.of(),
                List.of(),
                List.of(),
                "mapping-v1",
                null,
                List.of(),
                List.of(),
                List.of(),
                false));
    }

    @Test
    void copiesListsDefensivelyAndMakesThemImmutable() {
        NormalizedFactObservation observation = knownObservation();
        List<NormalizedFactObservation> observations = new ArrayList<>(List.of(observation));
        List<String> reasonCodes = new ArrayList<>(List.of("MAPPING_APPLIED"));
        List<String> unresolvedQuestions = new ArrayList<>(List.of("Q1"));
        List<String> sourceReferences = new ArrayList<>(List.of("src-1"));
        List<String> evidenceReferences = new ArrayList<>(List.of("ev-1"));
        List<String> conflictReferences = new ArrayList<>(List.of("obs-2"));

        NormalizationResult result = result(
                NormalizationStatus.SUCCESS,
                observations,
                reasonCodes,
                unresolvedQuestions,
                "mapping-v1",
                "release-1",
                sourceReferences,
                evidenceReferences,
                conflictReferences,
                true);

        observations.add(knownObservation());
        reasonCodes.add("ADDED");
        unresolvedQuestions.add("Q2");
        sourceReferences.add("src-2");
        evidenceReferences.add("ev-2");
        conflictReferences.add("obs-3");

        assertEquals(List.of(observation), result.normalizedObservations());
        assertEquals(List.of("MAPPING_APPLIED"), result.reasonCodes());
        assertEquals(List.of("Q1"), result.unresolvedQuestions());
        assertEquals(List.of("src-1"), result.sourceReferences());
        assertEquals(List.of("ev-1"), result.evidenceReferences());
        assertEquals(List.of("obs-2"), result.conflictReferences());

        assertThrows(UnsupportedOperationException.class, () -> result.normalizedObservations().add(observation));
        assertThrows(UnsupportedOperationException.class, () -> result.reasonCodes().add("ADDED"));
        assertThrows(UnsupportedOperationException.class, () -> result.unresolvedQuestions().add("Q2"));
        assertThrows(UnsupportedOperationException.class, () -> result.sourceReferences().add("src-2"));
        assertThrows(UnsupportedOperationException.class, () -> result.evidenceReferences().add("ev-2"));
        assertThrows(UnsupportedOperationException.class, () -> result.conflictReferences().add("obs-3"));
    }

    @Test
    void equalsAndHashCodeForEquivalentResults() {
        NormalizationResult first = successResult();
        NormalizationResult second = result(
                NormalizationStatus.SUCCESS,
                new ArrayList<>(List.of(knownObservation())),
                new ArrayList<>(List.of("MAPPING_APPLIED")),
                new ArrayList<>(),
                "mapping-v1",
                "release-1",
                new ArrayList<>(List.of("src-1")),
                new ArrayList<>(List.of("ev-1")),
                new ArrayList<>(),
                true);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void differsWhenStatusSafetyReasonsObservationsOrMappingReferencesDiffer() {
        NormalizationResult base = successResult();

        assertNotEquals(base, result(
                NormalizationStatus.BLOCKED,
                List.of(knownObservation()),
                List.of("MAPPING_APPLIED"),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of("src-1"),
                List.of("ev-1"),
                List.of(),
                true));

        assertNotEquals(base, result(
                NormalizationStatus.SUCCESS,
                List.of(knownObservation()),
                List.of("OTHER_REASON"),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of("src-1"),
                List.of("ev-1"),
                List.of(),
                true));

        assertNotEquals(base, result(
                NormalizationStatus.SUCCESS,
                List.of(knownObservation("mapping-2", "mapping-v1")),
                List.of("MAPPING_APPLIED"),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of("src-1"),
                List.of("ev-1"),
                List.of(),
                true));

        assertNotEquals(base, result(
                NormalizationStatus.SUCCESS,
                List.of(knownObservation()),
                List.of("MAPPING_APPLIED"),
                List.of(),
                "mapping-v2",
                "release-1",
                List.of("src-1"),
                List.of("ev-1"),
                List.of(),
                true));

        assertNotEquals(base, result(
                NormalizationStatus.SUCCESS,
                List.of(knownObservation()),
                List.of("MAPPING_APPLIED"),
                List.of(),
                "mapping-v1",
                "release-2",
                List.of("src-1"),
                List.of("ev-1"),
                List.of(),
                true));

        assertNotEquals(base, result(
                NormalizationStatus.SUCCESS,
                List.of(knownObservation()),
                List.of("MAPPING_APPLIED"),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of("src-1"),
                List.of("ev-1"),
                List.of(),
                false));
    }

    @Test
    void normalizerSuccessWithKnownObservationIsSafeForFactResolution() {
        NormalizationResult result = new EvidenceToFactNormalizer()
                .normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                        List.of(observation("obs-1", true)),
                        Set.of(FactKey.LAND_RECORD),
                        context(),
                        List.of(activeMapping(false))))
                .get(0);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertEquals(1, result.normalizedObservations().size());
        assertEquals(KnowledgeState.KNOWN, result.normalizedObservations().get(0).factObservation().knowledgeState());
        assertEquals("mapping-1", result.normalizedObservations().get(0).mappingId());
        assertEquals("mapping-v1", result.mappingVersion());
        assertEquals("release-1", result.releaseReference());
        assertTrue(result.safeForFactResolution());
    }

    @Test
    void normalizerSuccessWithoutKnownObservationIsNotSafeForFactResolution() {
        NormalizationResult result = new EvidenceToFactNormalizer()
                .normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                        List.of(),
                        Set.of(FactKey.LAND_RECORD),
                        context(),
                        List.of(activeMapping(false))))
                .get(0);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.normalizedObservations().isEmpty());
        assertFalse(result.safeForFactResolution());
    }

    @Test
    void normalizerNonSuccessResultsAreNotSafeForFactResolution() {
        NormalizationResult conflicting = new EvidenceToFactNormalizer()
                .normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                        List.of(observation("obs-1", true), observation("obs-2", true)),
                        Set.of(FactKey.LAND_RECORD),
                        context(),
                        List.of(activeMapping(false))))
                .get(0);
        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, conflicting.status());
        assertFalse(conflicting.safeForFactResolution());

        NormalizationResult missingMapping = new EvidenceToFactNormalizer()
                .normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                        List.of(observation("obs-1", true)),
                        Set.of(FactKey.LAND_RECORD),
                        context(),
                        List.of()))
                .get(0);
        assertEquals(NormalizationStatus.MISSING_MAPPING, missingMapping.status());
        assertFalse(missingMapping.safeForFactResolution());

        NormalizationResult insufficientProvenance = new EvidenceToFactNormalizer()
                .normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                        List.of(observation("obs-1", false)),
                        Set.of(FactKey.LAND_RECORD),
                        context(),
                        List.of(activeMapping(true))))
                .get(0);
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, insufficientProvenance.status());
        assertFalse(insufficientProvenance.safeForFactResolution());
    }

    private static NormalizationResult result(
            NormalizationStatus status,
            List<NormalizedFactObservation> normalizedObservations,
            List<String> reasonCodes,
            List<String> unresolvedQuestions,
            String mappingVersion,
            String releaseReference,
            List<String> sourceReferences,
            List<String> evidenceReferences,
            List<String> conflictReferences,
            boolean safeForFactResolution) {
        return new NormalizationResult(
                status,
                FactKey.LAND_RECORD,
                normalizedObservations,
                reasonCodes,
                unresolvedQuestions,
                mappingVersion,
                releaseReference,
                sourceReferences,
                evidenceReferences,
                conflictReferences,
                safeForFactResolution);
    }

    private static NormalizationResult successResult() {
        return result(
                NormalizationStatus.SUCCESS,
                List.of(knownObservation()),
                List.of("MAPPING_APPLIED"),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of("src-1"),
                List.of("ev-1"),
                List.of(),
                true);
    }

    private static NormalizationResult emptyResult(NormalizationStatus status) {
        return result(
                status,
                List.of(),
                List.of(),
                List.of(),
                "mapping-v1",
                "release-1",
                List.of(),
                List.of(),
                List.of(),
                false);
    }

    private static NormalizedFactObservation knownObservation() {
        return knownObservation("mapping-1", "mapping-v1");
    }

    private static NormalizedFactObservation knownObservation(String mappingId, String mappingVersion) {
        return normalizedFactObservation(KnowledgeState.KNOWN, Optional.of("value-1"), mappingId, mappingVersion);
    }

    private static NormalizedFactObservation normalizedFactObservation(
            KnowledgeState knowledgeState,
            Optional<Object> value,
            String mappingId,
            String mappingVersion) {
        FactObservation factObservation = new FactObservation(
                FactKey.LAND_RECORD,
                knowledgeState,
                value,
                Optional.empty(),
                "subject-1",
                List.of("ev-1"),
                List.of("src-1"),
                Instant.parse("2026-01-01T00:00:00Z"),
                "normalizer-v1",
                Optional.of(LocalDate.of(2026, 1, 1)),
                Optional.of(LocalDate.of(2026, 12, 31)),
                Optional.of("KA"),
                FactObservation.ObservationDimension.SUBSTANTIVE);
        return new NormalizedFactObservation(
                factObservation,
                "obs-1",
                mappingId,
                mappingVersion,
                List.of("check-1"),
                List.of("obs-1"),
                List.of(),
                List.of("MAPPING_APPLIED"));
    }

    private static NormalizationContext context() {
        return new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "KA",
                "scope",
                "normalizer-v1",
                Optional.of("mapping-v1"),
                Optional.of("release-1"),
                Optional.of("assessment-1"));
    }

    private static EvidenceToFactMapping activeMapping(boolean requiresProvenance) {
        return new EvidenceToFactMapping(
                "mapping-1",
                "mapping-v1",
                "land-route",
                Set.of("check-1"),
                EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false,
                requiresProvenance,
                null,
                false,
                Optional.empty(),
                false,
                false,
                FactKey.LAND_RECORD,
                FactObservation.ObservationDimension.SUBSTANTIVE,
                (observation, mapping, ctx) -> new EvidenceToFactMapping.ConvertedFact(
                        KnowledgeState.KNOWN,
                        Optional.of("value-" + observation.id().value())),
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

    private static EvidenceObservation observation(String id, boolean completeProvenance) {
        return new EvidenceObservation(
                new EvidenceObservationId(id),
                new EvidenceSubjectReference("subject-1"),
                new VersionReference("evidence", "v1"),
                "LAND_RECORD",
                EvidenceDimension.SUBSTANTIVE,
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
                List.of(new ScopedEvidenceCheck(
                        new EvidenceCheckId("check-1"),
                        EvidenceCheckType.SOURCE_ATTRIBUTION,
                        EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                        new EvidenceSubjectReference("subject-1"),
                        "scope",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        List.of(new VersionReference("source", "v1")))),
                List.of(),
                new EvidenceProvenance(
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of(Instant.parse("2026-01-01T00:00:00Z")),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty()),
                completeProvenance
                        ? ProvenanceAssessment.notAssessed()
                        : ProvenanceAssessment.unknown(Optional.empty(), Optional.of("missing")),
                Instant.parse("2026-01-01T00:00:00Z"),
                Optional.of(Instant.parse("2025-01-01T00:00:00Z")),
                Optional.of(Instant.parse("2027-01-01T00:00:00Z")),
                List.of());
    }
}