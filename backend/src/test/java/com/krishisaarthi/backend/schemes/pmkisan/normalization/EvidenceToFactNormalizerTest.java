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
import com.krishisaarthi.backend.schemes.pmkisan.normalization.EvidenceToFactNormalizer.NormalizationRequest;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvidenceToFactNormalizerTest {

    @Test
    void missingMappingReturnsMissingMapping() {
        NormalizationContext context = context("mapping-v1");
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of());
        List<NormalizationResult> results = new EvidenceToFactNormalizer().normalize(request);
        assertEquals(1, results.size());
        assertEquals(NormalizationStatus.MISSING_MAPPING, results.get(0).status());
        assertFalse(results.get(0).safeForFactResolution());
    }

    @Test
    void deterministicRepeatedNormalization() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = mapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        List<NormalizationResult> first = new EvidenceToFactNormalizer().normalize(request);
        List<NormalizationResult> second = new EvidenceToFactNormalizer().normalize(request);
        assertEquals(first, second);
    }

    @Test
    void nonSubstantiveObservationDoesNotProduceSubstantiveFact() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = mapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.TECHNICAL);
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        NormalizationResult result = new EvidenceToFactNormalizer().normalize(request).get(0);
        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertEquals(FactObservation.ObservationDimension.TECHNICAL, result.normalizedObservations().get(0).factObservation().dimension());
    }

    @Test
    void verificationPresenceIsNotVerificationSuccess() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = mapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.PENDING)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, new EvidenceToFactNormalizer().normalize(request).get(0).status());
    }

    @Test
    void oneToOneMappingProducesKnownFact() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = mapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        NormalizationResult result = new EvidenceToFactNormalizer().normalize(request).get(0);
        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.safeForFactResolution());
        assertEquals(KnowledgeState.KNOWN, result.normalizedObservations().get(0).factObservation().knowledgeState());
        assertEquals("obs-1", result.normalizedObservations().get(0).evidenceObservationId());
        assertEquals("mapping-1", result.normalizedObservations().get(0).mappingId());
    }

    @Test
    void conflictingEvidencePreservesConflict() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = mapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK, "value-a"),
                        observation("obs-2", EvidenceCheckStatus.VERIFIED_FOR_CHECK, "value-b")),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        NormalizationResult result = new EvidenceToFactNormalizer().normalize(request).get(0);
        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertFalse(result.safeForFactResolution());
    }

    @Test
    void missingProvenanceIsInsufficient() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = mapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE, true);
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK, false)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, new EvidenceToFactNormalizer().normalize(request).get(0).status());
    }

    @Test
    void jurisdictionMismatchBlocksMapping() {
        NormalizationContext context = new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "MH",
                "scope",
                "normalizer-v1",
                Optional.of("mapping-v1"));
        EvidenceToFactMapping mapping = mapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE, "KA");
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        assertEquals(NormalizationStatus.BLOCKED, new EvidenceToFactNormalizer().normalize(request).get(0).status());
    }

    @Test
    void emptyEvidenceWithUsableMappingIsSuccessWithNoFacts() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = mapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationRequest request = new NormalizationRequest(
                List.of(),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        NormalizationResult result = new EvidenceToFactNormalizer().normalize(request).get(0);
        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.normalizedObservations().isEmpty());
    }

    private NormalizationContext context(String mappingVersion) {
        return new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "KA",
                "scope",
                "normalizer-v1",
                Optional.of(mappingVersion != null ? mappingVersion : "mapping-v1"));
    }

    private EvidenceToFactMapping mapping(String id, FactKey factKey, FactObservation.ObservationDimension dimension) {
        return mapping(id, factKey, dimension, false, null);
    }

    private EvidenceToFactMapping mapping(String id, FactKey factKey, FactObservation.ObservationDimension dimension, boolean requiresProvenance) {
        return mapping(id, factKey, dimension, requiresProvenance, null);
    }

    private EvidenceToFactMapping mapping(String id, FactKey factKey, FactObservation.ObservationDimension dimension, String requiredJurisdiction) {
        return mapping(id, factKey, dimension, false, requiredJurisdiction);
    }

    private EvidenceToFactMapping mapping(String id, FactKey factKey, FactObservation.ObservationDimension dimension, boolean requiresProvenance, String requiredJurisdiction) {
        return new EvidenceToFactMapping(
                id,
                "mapping-v1",
                "land-route",
                Set.of("check-1"),
                EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false,
                requiresProvenance,
                null,
                requiredJurisdiction != null,
                Optional.ofNullable(requiredJurisdiction),
                false,
                false,
                factKey,
                dimension,
                (observation, mapping, ctx) -> new EvidenceToFactMapping.ConvertedFact(KnowledgeState.KNOWN, Optional.of("value-" + observation.id().value())),
                "scope",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                true,
                "approval-1",
                "ACTIVE",
                LocalDate.of(2026, 1, 1),
                "release-1",
                "release-v1");
    }

    private EvidenceObservation observation(String id, EvidenceCheckStatus status) {
        return observation(id, status, true, "value-" + id);
    }

    private EvidenceObservation observation(String id, EvidenceCheckStatus status, boolean completeProvenance) {
        return observation(id, status, completeProvenance, "value-" + id);
    }

    private EvidenceObservation observation(String id, EvidenceCheckStatus status, String value) {
        return observation(id, status, true, value);
    }

    private EvidenceObservation observation(String id, EvidenceCheckStatus status, boolean completeProvenance, String value) {
        return new EvidenceObservation(
                new EvidenceObservationId(id),
                new EvidenceSubjectReference("subject-1"),
                new com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference("evidence", "v1"),
                "LAND_RECORD",
                EvidenceDimension.SUBSTANTIVE,
                ObservationContext.notSupplied(),
                new EvidenceAvailabilityAssessment(EvidenceAvailability.RECEIVED,
                        Optional.of(new com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference("evidence", "v1")),
                        Optional.empty(),
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Optional.empty()),
                new AttributionAssessment(AttributionStatus.NOT_ASSESSED, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()),
                List.of(new ScopedEvidenceCheck(
                        new EvidenceCheckId("check-1"),
                        EvidenceCheckType.SOURCE_ATTRIBUTION,
                        status,
                        new EvidenceSubjectReference("subject-1"),
                        "scope",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        List.of(new com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference("source", "v1")))),
                List.of(),
                new EvidenceProvenance(Optional.empty(), Optional.empty(), Optional.of(Instant.parse("2026-01-01T00:00:00Z")), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()),
                completeProvenance ? ProvenanceAssessment.notAssessed() : ProvenanceAssessment.unknown(Optional.empty(), Optional.of("missing")),
                Instant.parse("2026-01-01T00:00:00Z"),
                Optional.empty(),
                Optional.empty(),
                List.of());
    }
}
