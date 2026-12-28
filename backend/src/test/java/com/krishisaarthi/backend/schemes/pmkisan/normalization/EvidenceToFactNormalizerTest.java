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
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.AssessmentContext;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactResolver;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.ResolvedFact;
import com.krishisaarthi.backend.schemes.pmkisan.normalization.EvidenceToFactNormalizer.NormalizationRequest;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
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
    void deterministicDifferentInputOrderSameLogicalResult() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationRequest requestA = new NormalizationRequest(
                List.of(observation("obs-b", EvidenceCheckStatus.VERIFIED_FOR_CHECK), observation("obs-a", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        NormalizationRequest requestB = new NormalizationRequest(
                List.of(observation("obs-a", EvidenceCheckStatus.VERIFIED_FOR_CHECK), observation("obs-b", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        List<NormalizationResult> resultA = new EvidenceToFactNormalizer().normalize(requestA);
        List<NormalizationResult> resultB = new EvidenceToFactNormalizer().normalize(requestB);
        assertEquals(resultA, resultB);
    }

    @Test
    void duplicateObservationsAreStable() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        EvidenceObservation obs = observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK);
        NormalizationRequest request = new NormalizationRequest(
                List.of(obs, obs),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        List<NormalizationResult> results = new EvidenceToFactNormalizer().normalize(request);
        assertEquals(1, results.size());
        assertEquals(2, results.get(0).normalizedObservations().size());
    }

    @Test
    void missingProvenanceIsInsufficient() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE, true);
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
                Optional.of("mapping-v1"),
                Optional.of("release-1"),
                Optional.of("assessment-1"));
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE, false, "KA");
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        assertEquals(NormalizationStatus.BLOCKED, new EvidenceToFactNormalizer().normalize(request).get(0).status());
    }

    @Test
    void pinReleaseMismatchIsBlocked() {
        NormalizationContext context = new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "KA",
                "scope",
                "normalizer-v1",
                Optional.of("mapping-v1"),
                Optional.of("release-other"),
                Optional.of("assessment-1"));
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        assertEquals(NormalizationStatus.BLOCKED, new EvidenceToFactNormalizer().normalize(request).get(0).status());
    }

    @Test
    void pinVersionMismatchIsBlocked() {
        NormalizationContext context = new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "KA",
                "scope",
                "normalizer-v1",
                Optional.of("mapping-other"),
                Optional.of("release-1"),
                Optional.of("assessment-1"));
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        assertEquals(NormalizationStatus.BLOCKED, new EvidenceToFactNormalizer().normalize(request).get(0).status());
    }

    @Test
    void expiredMappingIsBlocked() {
        NormalizationContext context = new NormalizationContext(
                LocalDate.of(2027, 1, 1),
                Instant.parse("2027-01-01T00:00:00Z"),
                "KA",
                "scope",
                "normalizer-v1",
                Optional.of("mapping-v1"),
                Optional.of("release-1"),
                Optional.of("assessment-1"));
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        assertEquals(NormalizationStatus.BLOCKED, new EvidenceToFactNormalizer().normalize(request).get(0).status());
    }

    @Test
    void supersededMappingIsNotUsable() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = new EvidenceToFactMapping(
                "mapping-1", "mapping-v1", "land-route",
                Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false, false, null, false, Optional.empty(), false, false,
                FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                (o, m, c) -> new EvidenceToFactMapping.ConvertedFact(KnowledgeState.KNOWN, Optional.of("v")),
                "scope", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                MappingLifecycle.SUPERSEDED, "approval-1", LocalDate.of(2026, 1, 1),
                new MappingRelease("release-1", "release-v1"), true,
                Optional.of("mapping-v2"), Optional.empty());
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        assertEquals(NormalizationStatus.BLOCKED, new EvidenceToFactNormalizer().normalize(request).get(0).status());
    }

    @Test
    void revokedMappingIsNotUsable() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = new EvidenceToFactMapping(
                "mapping-1", "mapping-v1", "land-route",
                Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false, false, null, false, Optional.empty(), false, false,
                FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                (o, m, c) -> new EvidenceToFactMapping.ConvertedFact(KnowledgeState.KNOWN, Optional.of("v")),
                "scope", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                MappingLifecycle.REVOKED, "approval-1", LocalDate.of(2026, 1, 1),
                new MappingRelease("release-1", "release-v1"), true,
                Optional.empty(), Optional.of(LocalDate.of(2026, 6, 1)));
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        assertEquals(NormalizationStatus.BLOCKED, new EvidenceToFactNormalizer().normalize(request).get(0).status());
    }

    @Test
    void draftMappingIsNotUsable() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = new EvidenceToFactMapping(
                "mapping-1", "mapping-v1", "land-route",
                Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false, false, null, false, Optional.empty(), false, false,
                FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                (o, m, c) -> new EvidenceToFactMapping.ConvertedFact(KnowledgeState.KNOWN, Optional.of("v")),
                "scope", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                MappingLifecycle.DRAFT, "", LocalDate.of(2026, 1, 1),
                new MappingRelease("release-1", "release-v1"), true,
                Optional.empty(), Optional.empty());
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        assertEquals(NormalizationStatus.BLOCKED, new EvidenceToFactNormalizer().normalize(request).get(0).status());
    }

    @Test
    void notYetEffectiveMappingIsBlocked() {
        NormalizationContext context = new NormalizationContext(
                LocalDate.of(2025, 12, 31),
                Instant.parse("2025-12-31T00:00:00Z"),
                "KA", "scope", "normalizer-v1",
                Optional.of("mapping-v1"), Optional.of("release-1"), Optional.of("assessment-1"));
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        assertEquals(NormalizationStatus.BLOCKED, new EvidenceToFactNormalizer().normalize(request).get(0).status());
    }

    @Test
    void boundaryEffectiveFromIsUsable() {
        NormalizationContext context = new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "KA", "scope", "normalizer-v1",
                Optional.of("mapping-v1"), Optional.of("release-1"), Optional.of("assessment-1"));
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        NormalizationResult result = new EvidenceToFactNormalizer().normalize(request).get(0);
        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.safeForFactResolution());
    }

    @Test
    void boundaryEffectiveUntilIsUsable() {
        NormalizationContext context = new NormalizationContext(
                LocalDate.of(2026, 12, 31),
                Instant.parse("2026-12-31T00:00:00Z"),
                "KA", "scope", "normalizer-v1",
                Optional.of("mapping-v1"), Optional.of("release-1"), Optional.of("assessment-1"));
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        NormalizationResult result = new EvidenceToFactNormalizer().normalize(request).get(0);
        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.safeForFactResolution());
    }

    @Test
    void nonSubstantiveObservationDoesNotProduceSubstantiveFact() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.TECHNICAL);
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
    void emptyEvidenceWithUsableMappingIsSuccessWithNoFacts() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationRequest request = new NormalizationRequest(
                List.of(),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping));
        NormalizationResult result = new EvidenceToFactNormalizer().normalize(request).get(0);
        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.normalizedObservations().isEmpty());
    }

    @Test
    void validatePinReturnsValidForUsableMapping() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        AssessmentPin pin = new AssessmentPin("mapping-1", "mapping-v1", "release-1", "release-v1",
                Optional.of("assessment-1"), "normalizer-v1");
        PinValidationResult result = new EvidenceToFactNormalizer().validatePin(pin, mapping, context);
        assertEquals(PinValidationResult.VALID, result);
    }

    @Test
    void validatePinReturnsVersionMismatchForWrongRelease() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        AssessmentPin pin = new AssessmentPin("mapping-1", "mapping-v1", "release-other", "release-v1",
                Optional.of("assessment-1"), "normalizer-v1");
        PinValidationResult result = new EvidenceToFactNormalizer().validatePin(pin, mapping, context);
        assertEquals(PinValidationResult.VERSION_MISMATCH, result);
    }

    @Test
    void oneToOneMappingProducesKnownFact() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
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
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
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
    void validationFailsOnInvalidEffectivePeriod() {
        assertThrows(IllegalArgumentException.class, () -> new EvidenceToFactMapping(
                "mapping-1", "mapping-v1", "land-route",
                Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false, false, null, false, Optional.empty(), false, false,
                FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                (o, m, c) -> new EvidenceToFactMapping.ConvertedFact(KnowledgeState.KNOWN, Optional.of("v")),
                "scope", LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1),
                MappingLifecycle.ACTIVE, "approval-1", LocalDate.of(2026, 1, 1),
                new MappingRelease("release-1", "release-v1"), true,
                Optional.empty(), Optional.empty()));
    }

    @Test
    void repeatedExecutionAfterUnrelatedMappingAdditionIsStable() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        EvidenceToFactMapping unrelated = activeMapping("mapping-2", FactKey.LAND_RECORD, FactObservation.ObservationDimension.ADMINISTRATIVE);
        NormalizationRequest request = new NormalizationRequest(
                List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                Set.of(FactKey.LAND_RECORD),
                context,
                List.of(mapping, unrelated));
        List<NormalizationResult> result = new EvidenceToFactNormalizer().normalize(request);
        assertEquals(1, result.size());
        assertEquals(NormalizationStatus.SUCCESS, result.get(0).status());
    }

    @Test
    void normalizedObservationsResolveThroughFactResolver() {
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationContext context = context("mapping-v1");
        NormalizationResult result = new EvidenceToFactNormalizer()
                .normalize(new NormalizationRequest(
                        List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                        Set.of(FactKey.LAND_RECORD),
                        context,
                        List.of(mapping)))
                .get(0);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.safeForFactResolution());
        FactObservation normalized = result.normalizedObservations().get(0).factObservation();
        assertEquals("KA", normalized.jurisdiction().orElseThrow());
        assertEquals("normalizer-v1", normalized.normalizerVersion());
        assertEquals("mapping-v1", result.normalizedObservations().get(0).mappingVersion());

        AssessmentContext evaluationContext = new AssessmentContext(
                "assessment-1",
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "KA",
                "scope",
                "evaluator-1",
                "evaluator-v1",
                "normalizer-v1",
                Map.of(FactKey.LAND_RECORD,
                        result.normalizedObservations().stream().map(NormalizedFactObservation::factObservation).toList()));

        ResolvedFact resolved = new FactResolver().resolve(FactKey.LAND_RECORD, evaluationContext);
        assertEquals(KnowledgeState.KNOWN, resolved.state());
        assertEquals("value-obs-1", resolved.value().orElseThrow());
    }

    @Test
    void mixedEvidenceWithOneInsufficientObservationIsBlocked() {
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD,
                FactObservation.ObservationDimension.SUBSTANTIVE, true);
        NormalizationContext context = context("mapping-v1");
        NormalizationResult result = new EvidenceToFactNormalizer()
                .normalize(new NormalizationRequest(
                        List.of(
                                observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK, true, "value-1"),
                                observation("obs-2", EvidenceCheckStatus.VERIFIED_FOR_CHECK, false, "value-2")),
                        Set.of(FactKey.LAND_RECORD),
                        context,
                        List.of(mapping)))
                .get(0);

        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, result.status());
        assertTrue(result.normalizedObservations().isEmpty());
    }

    @Test
    void validatePinRejectsDifferentMappingId() {
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD,
                FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationContext context = context("mapping-v1");
        AssessmentPin pin = new AssessmentPin(
                "mapping-2", "mapping-v1", "release-1", "release-v1",
                Optional.of("assessment-1"), "normalizer-v1");

        assertEquals(PinValidationResult.VERSION_MISMATCH,
                new EvidenceToFactNormalizer().validatePin(pin, mapping, context));
    }

    @Test
    void activeMappingWithNullOptionalLinksIsUsable() {
        EvidenceToFactMapping mapping = new EvidenceToFactMapping(
                "mapping-1", "mapping-v1", "land-route",
                Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false, false, null, false, Optional.empty(), false, false,
                FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                (observation, m, c) -> new EvidenceToFactMapping.ConvertedFact(KnowledgeState.KNOWN, Optional.of("v")),
                "scope", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                MappingLifecycle.ACTIVE, "approval-1", LocalDate.of(2026, 1, 1),
                new MappingRelease("release-1", "release-v1"), true,
                null, null);

        assertTrue(new MappingGovernance().isUsable(mapping, context("mapping-v1")));
    }

    @Test
    void draftMappingWithNullApprovalIsNotUsable() {
        EvidenceToFactMapping mapping = new EvidenceToFactMapping(
                "mapping-1", "mapping-v1", "land-route",
                Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false, false, null, false, Optional.empty(), false, false,
                FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                (observation, m, c) -> new EvidenceToFactMapping.ConvertedFact(KnowledgeState.KNOWN, Optional.of("v")),
                "scope", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                MappingLifecycle.DRAFT, null, null,
                new MappingRelease("release-1", "release-v1"), true,
                Optional.empty(), Optional.empty());

        assertFalse(new MappingGovernance().isUsable(mapping, context("mapping-v1")));
    }

    @Test
    void mappingInDifferentApplicabilityScopeIsBlocked() {
        EvidenceToFactMapping mapping = activeMapping("mapping-1", FactKey.LAND_RECORD,
                FactObservation.ObservationDimension.SUBSTANTIVE);
        NormalizationContext otherScope = new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "KA",
                "other",
                "normalizer-v1",
                Optional.of("mapping-v1"),
                Optional.of("release-1"),
                Optional.of("assessment-1"));
        NormalizationResult result = new EvidenceToFactNormalizer()
                .normalize(new NormalizationRequest(
                        List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                        Set.of(FactKey.LAND_RECORD),
                        otherScope,
                        List.of(mapping)))
                .get(0);

        assertEquals(NormalizationStatus.BLOCKED, result.status());
    }

    private NormalizationContext context(String mappingVersion) {
        return new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "KA",
                "scope",
                "normalizer-v1",
                Optional.of(mappingVersion),
                Optional.of("release-1"),
                Optional.of("assessment-1"));
    }

    private EvidenceToFactMapping activeMapping(String id, FactKey factKey, FactObservation.ObservationDimension dimension) {
        return activeMapping(id, factKey, dimension, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
    }

    private EvidenceToFactMapping activeMapping(String id, FactKey factKey, FactObservation.ObservationDimension dimension,
                                                LocalDate effectiveFrom, LocalDate effectiveTo) {
        return activeMapping(id, factKey, dimension, effectiveFrom, effectiveTo, null);
    }

    private EvidenceToFactMapping activeMapping(String id, FactKey factKey, FactObservation.ObservationDimension dimension,
                                                LocalDate effectiveFrom, LocalDate effectiveTo, String requiredJurisdiction) {
        return activeMapping(id, factKey, dimension, effectiveFrom, effectiveTo, requiredJurisdiction, false);
    }

    private EvidenceToFactMapping activeMapping(String id, FactKey factKey, FactObservation.ObservationDimension dimension,
                                                boolean requiresProvenance) {
        return activeMapping(id, factKey, dimension, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null, requiresProvenance);
    }

    private EvidenceToFactMapping activeMapping(String id, FactKey factKey, FactObservation.ObservationDimension dimension,
                                                boolean requiresProvenance, String requiredJurisdiction) {
        return activeMapping(id, factKey, dimension, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), requiredJurisdiction, requiresProvenance);
    }

    private EvidenceToFactMapping activeMapping(String id, FactKey factKey, FactObservation.ObservationDimension dimension,
                                                LocalDate effectiveFrom, LocalDate effectiveTo, String requiredJurisdiction, boolean requiresProvenance) {
        return new EvidenceToFactMapping(
                id, "mapping-v1", "land-route",
                Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false, requiresProvenance, null, requiredJurisdiction != null, Optional.ofNullable(requiredJurisdiction),
                false, false,
                factKey, dimension,
                (observation, mapping, ctx) -> new EvidenceToFactMapping.ConvertedFact(KnowledgeState.KNOWN, Optional.of("value-" + observation.id().value())),
                "scope", effectiveFrom, effectiveTo,
                MappingLifecycle.ACTIVE, "approval-1", LocalDate.of(2026, 1, 1),
                new MappingRelease("release-1", "release-v1"), true,
                Optional.empty(), Optional.empty());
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
                Optional.of(Instant.parse("2025-01-01T00:00:00Z")),
                Optional.of(Instant.parse("2027-01-01T00:00:00Z")),
                List.of());
    }
}