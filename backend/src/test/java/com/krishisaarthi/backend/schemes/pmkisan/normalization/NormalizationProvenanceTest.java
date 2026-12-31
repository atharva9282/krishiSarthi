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
import com.krishisaarthi.backend.schemes.pmkisan.evidence.FreshnessAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.FreshnessStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ObservationContext;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ObservationContextStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceElement;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceRequirementManifest;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizationProvenanceTest {

    @Test
    void preservesEvidenceIdentityChecksAndSourceReferences() {
        NormalizationResult result = normalize(defaultMapping(), List.of(
                externalCompleteObservation("obs-1", "land-record",
                        List.of(verifiedCheck("check-1"), verifiedCheck("check-2")))));

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        NormalizedFactObservation normalized = result.normalizedObservations().get(0);
        assertEquals("obs-1", normalized.evidenceObservationId());
        assertEquals(List.of("check-1", "check-2"), normalized.supportingCheckIds());
        assertEquals(List.of("obs-1"), normalized.supportingEvidenceObservationIds());
        assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());

        FactObservation fact = normalized.factObservation();
        assertEquals(KnowledgeState.KNOWN, fact.knowledgeState());
        assertEquals("land-record", fact.value().orElseThrow());
        assertEquals(List.of("src-check-1", "src-check-2"), fact.evidenceReferences());
        assertEquals(List.of("locator-obs-1"), fact.sourceReferences());
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), fact.observedAt());
        assertEquals(Optional.of(LocalDate.of(2026, 1, 1)), fact.validFrom());
        assertEquals(Optional.of(LocalDate.of(2026, 12, 31)), fact.validTo());
        assertEquals(Optional.of("KA"), fact.jurisdiction());
        assertEquals("normalizer-v1", fact.normalizerVersion());
        assertEquals("check-1", fact.verification().orElseThrow().check());
        assertEquals("subject-1", fact.verification().orElseThrow().subjectReference());
        assertEquals(List.of("src-check-1"), fact.verification().orElseThrow().references());

        assertEquals("mapping-1", normalized.mappingId());
        assertEquals("mapping-v1", normalized.mappingVersion());
        assertEquals("mapping-v1", result.mappingVersion());
        assertEquals("release-1", result.releaseReference());
        assertEquals(List.of("obs-1"), result.evidenceReferences());
        assertEquals(List.of("locator-obs-1", "src-check-1", "src-check-2"), result.sourceReferences());
        assertTrue(result.safeForFactResolution());
    }

    @Test
    void preservesMappingVersionReleaseAndNormalizerVersion() {
        NormalizationResult result = normalize(defaultMapping(), List.of(
                externalCompleteObservation("obs-1", "land-record", List.of(verifiedCheck("check-1")))));

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        NormalizedFactObservation normalized = result.normalizedObservations().get(0);
        assertEquals("mapping-1", normalized.mappingId());
        assertEquals("mapping-v1", normalized.mappingVersion());
        assertEquals("mapping-v1", result.mappingVersion());
        assertEquals("release-1", result.releaseReference());
        assertEquals("normalizer-v1", normalized.factObservation().normalizerVersion());
    }

    @Test
    void preservesMultipleEvidenceObservationsContributingToOneFact() {
        NormalizationResult result = normalize(defaultMapping(), List.of(
                externalCompleteObservation("obs-1", "land-record", List.of(verifiedCheck("check-1"))),
                externalCompleteObservation("obs-2", "land-record", List.of(verifiedCheck("check-1"))),
                externalCompleteObservation("obs-3", "land-record", List.of(verifiedCheck("check-1")))));

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertEquals(3, result.normalizedObservations().size());
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), result.normalizedObservations().stream()
                .map(NormalizedFactObservation::evidenceObservationId)
                .toList());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.KNOWN, normalized.factObservation().knowledgeState());
            assertEquals("land-record", normalized.factObservation().value().orElseThrow());
            assertEquals(List.of("check-1"), normalized.supportingCheckIds());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.supportingEvidenceObservationIds());
            assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
            assertEquals("mapping-1", normalized.mappingId());
            assertEquals("mapping-v1", normalized.mappingVersion());
        }
        assertEquals(List.of("obs-1", "obs-2", "obs-3"), result.evidenceReferences());
        assertEquals(
                List.of("locator-obs-1", "locator-obs-2", "locator-obs-3", "src-check-1"),
                result.sourceReferences());
        assertTrue(result.safeForFactResolution());
    }

    @Test
    void conflictingObservationsRetainIndividualProvenance() {
        NormalizationResult result = normalize(defaultMapping(), List.of(
                externalCompleteObservation("obs-1", "value-1", List.of(verifiedCheck("check-1"))),
                externalCompleteObservation("obs-2", "value-2", List.of(verifiedCheck("check-1")))));

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertEquals(2, result.normalizedObservations().size());
        assertEquals(List.of("obs-1", "obs-2"), result.normalizedObservations().stream()
                .map(NormalizedFactObservation::evidenceObservationId)
                .toList());
        assertEquals(List.of("obs-1", "obs-2"), result.conflictReferences());
        assertFalse(result.safeForFactResolution());

        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
            assertEquals(List.of("check-1"), normalized.supportingCheckIds());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.supportingEvidenceObservationIds());
            assertTrue(normalized.conflictingEvidenceObservationIds().isEmpty());
            assertEquals(List.of("src-check-1"), normalized.factObservation().evidenceReferences());
            assertEquals(List.of("locator-" + normalized.evidenceObservationId()),
                    normalized.factObservation().sourceReferences());
            assertEquals(Instant.parse("2026-01-01T00:00:00Z"), normalized.factObservation().observedAt());
            assertEquals(Optional.of(LocalDate.of(2026, 1, 1)), normalized.factObservation().validFrom());
            assertEquals(Optional.of(LocalDate.of(2026, 12, 31)), normalized.factObservation().validTo());
            assertEquals(Optional.of("KA"), normalized.factObservation().jurisdiction());
        }
    }

    @Test
    void conversionLevelConflictsMarkIndividualObservations() {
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
                (observation, mappedMapping, ctx) -> new EvidenceToFactMapping.ConvertedFact(
                        KnowledgeState.CONFLICTING,
                        Optional.empty()),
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

        NormalizationResult result = normalize(mapping, List.of(
                externalCompleteObservation("obs-1", "value-1", List.of(verifiedCheck("check-1"))),
                externalCompleteObservation("obs-2", "value-2", List.of(verifiedCheck("check-1")))));

        assertEquals(NormalizationStatus.CONFLICTING_EVIDENCE, result.status());
        assertEquals(2, result.normalizedObservations().size());
        assertEquals(List.of("obs-1", "obs-2"), result.conflictReferences());
        assertFalse(result.safeForFactResolution());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.CONFLICTING, normalized.factObservation().knowledgeState());
            assertTrue(normalized.factObservation().value().isEmpty());
            assertEquals(List.of(normalized.evidenceObservationId()), normalized.conflictingEvidenceObservationIds());
            assertEquals(List.of("check-1"), normalized.supportingCheckIds());
            assertEquals(List.of("locator-" + normalized.evidenceObservationId()),
                    normalized.factObservation().sourceReferences());
        }
    }

    @Test
    void incompleteProvenancePreventsKnown() {
        EvidenceToFactMapping mapping = provenanceMapping();
        List<ProvenanceAssessment> incompleteAssessments = List.of(
                ProvenanceAssessment.notAssessed(),
                unknownProvenance("obs-1"),
                incompleteExternalProvenance("obs-1"));

        for (ProvenanceAssessment assessment : incompleteAssessments) {
            NormalizationResult result = normalize(mapping, List.of(
                    observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                            assessment, List.of(verifiedCheck("check-1")), List.of(),
                            ObservationContext.notSupplied(), receivedAvailability())));

            assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, result.status());
            assertTrue(result.normalizedObservations().isEmpty());
            assertFalse(result.safeForFactResolution());
            assertTrue(result.reasonCodes().contains("INSUFFICIENT_PROVENANCE"));
        }
    }

    @Test
    void missingProvenanceIsDistinguishableFromVerifiedProvenance() {
        EvidenceToFactMapping mapping = provenanceMapping();

        NormalizationResult missing = normalize(mapping, List.of(
                observation("obs-missing", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(), List.of(verifiedCheck("check-1")), List.of(),
                        ObservationContext.notSupplied(), receivedAvailability())));
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, missing.status());
        assertTrue(missing.normalizedObservations().isEmpty());
        assertFalse(missing.safeForFactResolution());

        NormalizationResult verified = normalize(mapping, List.of(
                externalCompleteObservation("obs-verified", "land-record", List.of(verifiedCheck("check-1")))));
        assertEquals(NormalizationStatus.SUCCESS, verified.status());
        assertEquals(1, verified.normalizedObservations().size());
        assertEquals(KnowledgeState.KNOWN, verified.normalizedObservations().get(0).factObservation().knowledgeState());
        assertTrue(verified.normalizedObservations().get(0).factObservation().verification().isPresent());
        assertTrue(verified.safeForFactResolution());
    }

    @Test
    void completeExternalAndLocalProvenanceBasesAreAccepted() {
        EvidenceToFactMapping mapping = provenanceMapping();
        NormalizationResult result = normalize(mapping, List.of(
                externalCompleteObservation("obs-external", "land-record", List.of(verifiedCheck("check-1"))),
                localCompleteObservation("obs-local", "land-record", List.of(verifiedCheck("check-1")))));

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertEquals(2, result.normalizedObservations().size());
        assertTrue(result.safeForFactResolution());
        for (NormalizedFactObservation normalized : result.normalizedObservations()) {
            assertEquals(KnowledgeState.KNOWN, normalized.factObservation().knowledgeState());
            assertEquals("mapping-1", normalized.mappingId());
            assertEquals("mapping-v1", normalized.mappingVersion());
        }
        NormalizedFactObservation external = result.normalizedObservations().stream()
                .filter(item -> "obs-external".equals(item.evidenceObservationId()))
                .findFirst()
                .orElseThrow();
        NormalizedFactObservation local = result.normalizedObservations().stream()
                .filter(item -> "obs-local".equals(item.evidenceObservationId()))
                .findFirst()
                .orElseThrow();
        assertEquals(List.of("locator-obs-external"), external.factObservation().sourceReferences());
        assertEquals(List.of("locator-full-obs-local"), local.factObservation().sourceReferences());
    }

    @Test
    void incompleteFreshnessPreventsKnown() {
        EvidenceToFactMapping mapping = freshnessMapping();
        List<List<FreshnessAssessment>> incompleteFreshness = List.of(
                List.of(),
                List.of(freshness("check-1", FreshnessStatus.STALE)),
                List.of(freshness("check-1", FreshnessStatus.NOT_ASSESSED)));

        for (List<FreshnessAssessment> freshnessAssessments : incompleteFreshness) {
            NormalizationResult result = normalize(mapping, List.of(
                    observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                            ProvenanceAssessment.notAssessed(), List.of(verifiedCheck("check-1")),
                            freshnessAssessments, ObservationContext.notSupplied(), receivedAvailability())));

            assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, result.status());
            assertTrue(result.normalizedObservations().isEmpty());
            assertFalse(result.safeForFactResolution());
            assertTrue(result.reasonCodes().contains("INSUFFICIENT_PROVENANCE"));
        }
    }

    @Test
    void missingOrPendingRequiredCheckPreventsKnown() {
        EvidenceToFactMapping mapping = defaultMapping();

        NormalizationResult missingCheck = normalize(mapping, List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(), List.of(verifiedCheck("check-2")), List.of(),
                        ObservationContext.notSupplied(), receivedAvailability())));
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, missingCheck.status());
        assertTrue(missingCheck.normalizedObservations().isEmpty());
        assertFalse(missingCheck.safeForFactResolution());

        NormalizationResult pendingCheck = normalize(mapping, List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(), List.of(check("check-1", EvidenceCheckStatus.PENDING)),
                        List.of(), ObservationContext.notSupplied(), receivedAvailability())));
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, pendingCheck.status());
        assertTrue(pendingCheck.normalizedObservations().isEmpty());
        assertFalse(pendingCheck.safeForFactResolution());

        NormalizationResult verifiedCheck = normalize(mapping, List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(), List.of(verifiedCheck("check-1")), List.of(),
                        ObservationContext.notSupplied(), receivedAvailability())));
        assertEquals(NormalizationStatus.SUCCESS, verifiedCheck.status());
        assertEquals(KnowledgeState.KNOWN, verifiedCheck.normalizedObservations().get(0).factObservation().knowledgeState());
        assertTrue(verifiedCheck.safeForFactResolution());
    }

    @Test
    void incompleteObservationContextPreventsKnown() {
        EvidenceToFactMapping mapping = contextMapping();

        NormalizationResult missingContext = normalize(mapping, List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(), List.of(verifiedCheck("check-1")), List.of(),
                        ObservationContext.notSupplied(), receivedAvailability())));
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, missingContext.status());
        assertTrue(missingContext.normalizedObservations().isEmpty());
        assertFalse(missingContext.safeForFactResolution());

        NormalizationResult suppliedContext = normalize(mapping, List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(), List.of(verifiedCheck("check-1")), List.of(),
                        ObservationContext.supplied(new VersionReference("context-1", "v1")),
                        receivedAvailability())));
        assertEquals(NormalizationStatus.SUCCESS, suppliedContext.status());
        assertEquals(KnowledgeState.KNOWN, suppliedContext.normalizedObservations().get(0).factObservation().knowledgeState());
        assertTrue(suppliedContext.safeForFactResolution());
    }

    @Test
    void unavailableEvidencePreventsKnown() {
        EvidenceToFactMapping mapping = defaultMapping();

        NormalizationResult unavailable = normalize(mapping, List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(), List.of(verifiedCheck("check-1")), List.of(),
                        ObservationContext.notSupplied(), unavailableAvailability())));
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, unavailable.status());
        assertTrue(unavailable.normalizedObservations().isEmpty());
        assertFalse(unavailable.safeForFactResolution());

        NormalizationResult received = normalize(mapping, List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(), List.of(verifiedCheck("check-1")), List.of(),
                        ObservationContext.notSupplied(), receivedAvailability())));
        assertEquals(NormalizationStatus.SUCCESS, received.status());
        assertEquals(KnowledgeState.KNOWN, received.normalizedObservations().get(0).factObservation().knowledgeState());
        assertTrue(received.safeForFactResolution());
    }

    @Test
    void incompleteValidityBoundsPreventKnown() {
        EvidenceToFactMapping mapping = validityMapping();

        NormalizationResult missingBounds = normalize(mapping, List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(), List.of(verifiedCheck("check-1")), List.of(),
                        ObservationContext.notSupplied(), receivedAvailability(), false)));
        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, missingBounds.status());
        assertTrue(missingBounds.normalizedObservations().isEmpty());
        assertFalse(missingBounds.safeForFactResolution());

        NormalizationResult completeBounds = normalize(mapping, List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(), List.of(verifiedCheck("check-1")), List.of(),
                        ObservationContext.notSupplied(), receivedAvailability(), true)));
        assertEquals(NormalizationStatus.SUCCESS, completeBounds.status());
        assertEquals(KnowledgeState.KNOWN, completeBounds.normalizedObservations().get(0).factObservation().knowledgeState());
        assertTrue(completeBounds.safeForFactResolution());
    }

    @Test
    void noVerificationIsInventedWhenNoCheckIsVerified() {
        NormalizationResult result = normalize(noRequiredCheckMapping(), List.of(
                observation("obs-1", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(),
                        List.of(check("check-1", EvidenceCheckStatus.PENDING)),
                        List.of(), ObservationContext.notSupplied(), receivedAvailability())));

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        NormalizedFactObservation normalized = result.normalizedObservations().get(0);
        assertEquals(KnowledgeState.KNOWN, normalized.factObservation().knowledgeState());
        assertTrue(normalized.factObservation().value().isPresent());
        assertTrue(normalized.factObservation().verification().isEmpty());
        assertFalse(result.safeForFactResolution());
        assertTrue(result.reasonCodes().isEmpty());
    }

    @Test
    void incompleteProvenanceBlocksFactEvenWhenAnotherObservationIsValid() {
        NormalizationResult result = normalize(provenanceMapping(), List.of(
                externalCompleteObservation("obs-1", "land-record", List.of(verifiedCheck("check-1"))),
                observation("obs-2", "land-record", EvidenceDimension.SUBSTANTIVE,
                        ProvenanceAssessment.notAssessed(), List.of(verifiedCheck("check-1")), List.of(),
                        ObservationContext.notSupplied(), receivedAvailability())));

        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, result.status());
        assertTrue(result.normalizedObservations().isEmpty());
        assertFalse(result.safeForFactResolution());
        assertTrue(result.reasonCodes().contains("INSUFFICIENT_PROVENANCE"));
    }

    private static NormalizationResult normalize(
            EvidenceToFactMapping mapping,
            List<EvidenceObservation> observations) {
        return new EvidenceToFactNormalizer()
                .normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                        observations,
                        Set.of(FactKey.LAND_RECORD),
                        context(),
                        List.of(mapping)))
                .get(0);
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

    private static EvidenceToFactMapping defaultMapping() {
        return mapping(Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                false, false, null, false);
    }

    private static EvidenceToFactMapping provenanceMapping() {
        return mapping(Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                false, true, null, false);
    }

    private static EvidenceToFactMapping freshnessMapping() {
        return mapping(Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                true, false, null, false);
    }

    private static EvidenceToFactMapping contextMapping() {
        return mapping(Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                false, false, ObservationContextStatus.SUPPLIED, false);
    }

    private static EvidenceToFactMapping validityMapping() {
        return mapping(Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                false, false, null, true);
    }

    private static EvidenceToFactMapping noRequiredCheckMapping() {
        return mapping(Set.of(), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                false, false, null, false);
    }

    private static EvidenceToFactMapping mapping(
            Set<String> requiredCheckIds,
            EvidenceCheckStatus requiredCheckStatus,
            boolean requiresFreshnessCurrent,
            boolean requiresProvenanceComplete,
            ObservationContextStatus requiredContextStatus,
            boolean requiresCompleteValidityBounds) {
        return new EvidenceToFactMapping(
                "mapping-1",
                "mapping-v1",
                "land-route",
                requiredCheckIds,
                requiredCheckStatus,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                requiresFreshnessCurrent,
                requiresProvenanceComplete,
                requiredContextStatus,
                false,
                Optional.empty(),
                requiresCompleteValidityBounds,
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

    private static EvidenceObservation externalCompleteObservation(
            String id,
            String claim,
            List<ScopedEvidenceCheck> checks) {
        return observation(
                id,
                claim,
                EvidenceDimension.SUBSTANTIVE,
                simpleProvenance(id),
                completeExternalProvenance(id),
                checks,
                List.of(),
                ObservationContext.notSupplied(),
                receivedAvailability(),
                true);
    }

    private static EvidenceObservation localCompleteObservation(
            String id,
            String claim,
            List<ScopedEvidenceCheck> checks) {
        EvidenceProvenance provenance = fullProvenance(id);
        ProvenanceAssessment assessment = ProvenanceAssessment.locallyValidated(
                fullManifest(),
                provenance,
                "assessment-local-" + id,
                Instant.parse("2026-01-01T00:00:00Z"));
        return observation(
                id,
                claim,
                EvidenceDimension.SUBSTANTIVE,
                provenance,
                assessment,
                checks,
                List.of(),
                ObservationContext.notSupplied(),
                receivedAvailability(),
                true);
    }

    private static EvidenceObservation observation(
            String id,
            String claim,
            EvidenceDimension dimension,
            ProvenanceAssessment assessment,
            List<ScopedEvidenceCheck> checks,
            List<FreshnessAssessment> freshness,
            ObservationContext context,
            EvidenceAvailabilityAssessment availability) {
        return observation(
                id,
                claim,
                dimension,
                simpleProvenance(id),
                assessment,
                checks,
                freshness,
                context,
                availability,
                true);
    }

    private static EvidenceObservation observation(
            String id,
            String claim,
            EvidenceDimension dimension,
            ProvenanceAssessment assessment,
            List<ScopedEvidenceCheck> checks,
            List<FreshnessAssessment> freshness,
            ObservationContext context,
            EvidenceAvailabilityAssessment availability,
            boolean completeValidity) {
        return observation(
                id,
                claim,
                dimension,
                simpleProvenance(id),
                assessment,
                checks,
                freshness,
                context,
                availability,
                completeValidity);
    }

    private static EvidenceObservation observation(
            String id,
            String claim,
            EvidenceDimension dimension,
            EvidenceProvenance provenance,
            ProvenanceAssessment assessment,
            List<ScopedEvidenceCheck> checks,
            List<FreshnessAssessment> freshness,
            ObservationContext context,
            EvidenceAvailabilityAssessment availability,
            boolean completeValidity) {
        return new EvidenceObservation(
                new EvidenceObservationId(id),
                new EvidenceSubjectReference("subject-1"),
                new VersionReference("evidence", "v1"),
                claim,
                dimension,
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
                Instant.parse("2026-01-01T00:00:00Z"),
                completeValidity
                        ? Optional.of(Instant.parse("2026-01-01T00:00:00Z"))
                        : Optional.empty(),
                completeValidity
                        ? Optional.of(Instant.parse("2026-12-31T23:59:59Z"))
                        : Optional.empty(),
                List.of());
    }

    private static ScopedEvidenceCheck verifiedCheck(String checkId) {
        return check(checkId, EvidenceCheckStatus.VERIFIED_FOR_CHECK);
    }

    private static ScopedEvidenceCheck check(String checkId, EvidenceCheckStatus status) {
        return new ScopedEvidenceCheck(
                new EvidenceCheckId(checkId),
                EvidenceCheckType.SOURCE_ATTRIBUTION,
                status,
                new EvidenceSubjectReference("subject-1"),
                "scope",
                Instant.parse("2026-01-01T00:00:00Z"),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                List.of(new VersionReference("src-" + checkId, "v1")));
    }

    private static FreshnessAssessment freshness(String checkId, FreshnessStatus status) {
        if (status == FreshnessStatus.CURRENT_FOR_CHECK || status == FreshnessStatus.STALE) {
            return new FreshnessAssessment(
                    new EvidenceCheckId(checkId),
                    status,
                    Optional.of("freshness-" + checkId),
                    Optional.of(new VersionReference("freshness-policy", "v1")),
                    Optional.of(Instant.parse("2026-01-01T00:00:00Z")),
                    Optional.empty());
        }
        if (status == FreshnessStatus.NOT_ASSESSED) {
            return new FreshnessAssessment(
                    new EvidenceCheckId(checkId),
                    FreshnessStatus.NOT_ASSESSED,
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty());
        }
        throw new AssertionError("Unexpected freshness status: " + status);
    }

    private static EvidenceAvailabilityAssessment receivedAvailability() {
        return new EvidenceAvailabilityAssessment(
                EvidenceAvailability.RECEIVED,
                Optional.of(new VersionReference("evidence", "v1")),
                Optional.empty(),
                Instant.parse("2026-01-01T00:00:00Z"),
                Optional.empty());
    }

    private static EvidenceAvailabilityAssessment unavailableAvailability() {
        return new EvidenceAvailabilityAssessment(
                EvidenceAvailability.SOURCE_UNAVAILABLE,
                Optional.empty(),
                Optional.of(new VersionReference("route-1", "v1")),
                Instant.parse("2026-01-01T00:00:00Z"),
                Optional.empty());
    }

    private static EvidenceProvenance simpleProvenance(String id) {
        return new EvidenceProvenance(
                Optional.empty(),
                Optional.empty(),
                Optional.of(Instant.parse("2026-01-01T00:00:00Z")),
                Optional.empty(),
                Optional.empty(),
                Optional.of("locator-" + id),
                Optional.empty(),
                Optional.empty());
    }

    private static EvidenceProvenance fullProvenance(String id) {
        return new EvidenceProvenance(
                Optional.of(new VersionReference("source-" + id, "v1")),
                Optional.of(Instant.parse("2026-01-01T00:00:00Z")),
                Optional.of(Instant.parse("2026-01-01T00:00:00Z")),
                Optional.of("actor-" + id),
                Optional.of(new VersionReference("method-" + id, "v1")),
                Optional.of("locator-full-" + id),
                Optional.of(new VersionReference("verification-" + id, "v1")),
                Optional.of(new VersionReference("version-" + id, "v1")));
    }

    private static ProvenanceRequirementManifest fullManifest() {
        return new ProvenanceRequirementManifest(
                new VersionReference("route-requirements", "v1"),
                Set.of(
                        ProvenanceElement.SOURCE_IDENTITY,
                        ProvenanceElement.ACQUISITION_TIME,
                        ProvenanceElement.OBSERVATION_TIME,
                        ProvenanceElement.RECORDING_ACTOR_OR_PROCESS,
                        ProvenanceElement.METHOD_OR_PROVIDER,
                        ProvenanceElement.SOURCE_LOCATOR,
                        ProvenanceElement.VERIFICATION_REFERENCE,
                        ProvenanceElement.VERSION_INFORMATION));
    }

    private static ProvenanceAssessment completeExternalProvenance(String id) {
        return ProvenanceAssessment.externalAssertion(
                ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE,
                new VersionReference("route-requirements", "v1"),
                "assessment-external-" + id,
                Instant.parse("2026-01-01T00:00:00Z"),
                Set.of(ProvenanceElement.SOURCE_LOCATOR),
                Set.of(),
                Optional.empty());
    }

    private static ProvenanceAssessment incompleteExternalProvenance(String id) {
        return ProvenanceAssessment.externalAssertion(
                ProvenanceStatus.INCOMPLETE,
                new VersionReference("route-requirements", "v1"),
                "assessment-incomplete-" + id,
                Instant.parse("2026-01-01T00:00:00Z"),
                Set.of(ProvenanceElement.SOURCE_LOCATOR),
                Set.of(ProvenanceElement.VERIFICATION_REFERENCE),
                Optional.of("missing verification reference"));
    }

    private static ProvenanceAssessment unknownProvenance(String id) {
        return ProvenanceAssessment.unknown(
                Optional.empty(),
                Optional.of("missing provenance for " + id));
    }
}