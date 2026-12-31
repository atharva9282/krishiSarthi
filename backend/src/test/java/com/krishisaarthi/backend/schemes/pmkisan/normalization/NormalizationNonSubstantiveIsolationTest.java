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
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizationNonSubstantiveIsolationTest {

    private static final Instant BASE = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant END = Instant.parse("2026-12-31T23:59:59Z");

    @Test
    void administrativeObservationThroughAdministrativeMappingRemainsNonSubstantive() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-admin",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.ADMINISTRATIVE),
                FactObservation.ObservationDimension.ADMINISTRATIVE,
                false);
        EvidenceObservation observation = observation(
                "obs-admin",
                "administrative-record",
                EvidenceDimension.ADMINISTRATIVE,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);

        NormalizationResult result = normalize(observation, mapping);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertNonSubstantivePreserved(
                result,
                "obs-admin",
                FactObservation.ObservationDimension.ADMINISTRATIVE,
                "mapping-admin");
    }

    @Test
    void paymentObservationThroughPaymentMappingRemainsNonSubstantive() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-payment",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.PAYMENT),
                FactObservation.ObservationDimension.PAYMENT,
                false);
        EvidenceObservation observation = observation(
                "obs-payment",
                "payment-record",
                EvidenceDimension.PAYMENT,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);

        NormalizationResult result = normalize(observation, mapping);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertNonSubstantivePreserved(
                result,
                "obs-payment",
                FactObservation.ObservationDimension.PAYMENT,
                "mapping-payment");
    }

    @Test
    void technicalObservationThroughTechnicalMappingRemainsNonSubstantive() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-technical",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.TECHNICAL),
                FactObservation.ObservationDimension.TECHNICAL,
                false);
        EvidenceObservation observation = observation(
                "obs-technical",
                "technical-record",
                EvidenceDimension.TECHNICAL,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);

        NormalizationResult result = normalize(observation, mapping);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertNonSubstantivePreserved(
                result,
                "obs-technical",
                FactObservation.ObservationDimension.TECHNICAL,
                "mapping-technical");
    }

    @Test
    void administrativeObservationWithSubstantiveOutputMappingIsNotPromoted() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-admin-to-substantive",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.ADMINISTRATIVE),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        EvidenceObservation observation = observation(
                "obs-admin",
                "administrative-record",
                EvidenceDimension.ADMINISTRATIVE,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);

        NormalizationResult result = normalize(observation, mapping);

        assertNoSubstantiveFact(result);
    }

    @Test
    void paymentObservationWithSubstantiveOutputMappingIsNotPromoted() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-payment-to-substantive",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.PAYMENT),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        EvidenceObservation observation = observation(
                "obs-payment",
                "payment-record",
                EvidenceDimension.PAYMENT,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);

        NormalizationResult result = normalize(observation, mapping);

        assertNoSubstantiveFact(result);
    }

    @Test
    void technicalObservationWithSubstantiveOutputMappingIsNotPromoted() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-technical-to-substantive",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.TECHNICAL),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        EvidenceObservation observation = observation(
                "obs-technical",
                "technical-record",
                EvidenceDimension.TECHNICAL,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);

        NormalizationResult result = normalize(observation, mapping);

        assertNoSubstantiveFact(result);
    }

    @Test
    void substantiveMappingRejectsNonSubstantiveInputs() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-substantive",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);

        for (EvidenceDimension dimension : List.of(
                EvidenceDimension.ADMINISTRATIVE,
                EvidenceDimension.PAYMENT,
                EvidenceDimension.TECHNICAL)) {
            NormalizationResult result = normalize(
                    observation(
                            "obs-" + dimension.name().toLowerCase(),
                            "non-substantive",
                            dimension,
                            EvidenceCheckStatus.VERIFIED_FOR_CHECK),
                    mapping);

            assertEquals(NormalizationStatus.UNSUPPORTED_EVIDENCE, result.status());
            assertTrue(result.normalizedObservations().isEmpty());
            assertFalse(result.safeForFactResolution());
        }
    }

    @Test
    void mixedSubstantiveAndNonSubstantiveObservationsDoNotPromoteTheNonSubstantiveOne() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-substantive",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        EvidenceObservation substantive = observation(
                "obs-substantive",
                "substantive-record",
                EvidenceDimension.SUBSTANTIVE,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);
        EvidenceObservation administrative = observation(
                "obs-administrative",
                "administrative-record",
                EvidenceDimension.ADMINISTRATIVE,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);

        NormalizationResult result = normalize(List.of(substantive, administrative), mapping);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertEquals(1, result.normalizedObservations().size());
        NormalizedFactObservation normalized = result.normalizedObservations().get(0);
        assertEquals("obs-substantive", normalized.evidenceObservationId());
        assertEquals(FactObservation.ObservationDimension.SUBSTANTIVE, normalized.factObservation().dimension());
        assertTrue(result.safeForFactResolution());
        assertEquals(List.of("obs-substantive"), result.evidenceReferences());
        assertFalse(result.evidenceReferences().contains("obs-administrative"));
    }

    @Test
    void administrativeIncompleteObservationDoesNotCreateSubstantiveIneligibility() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-admin",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.ADMINISTRATIVE),
                FactObservation.ObservationDimension.ADMINISTRATIVE,
                true);
        EvidenceObservation observation = observation(
                "obs-admin-incomplete",
                "administrative-record",
                EvidenceDimension.ADMINISTRATIVE,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);

        NormalizationResult result = normalize(observation, mapping);

        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, result.status());
        assertTrue(result.normalizedObservations().isEmpty());
        assertFalse(result.safeForFactResolution());
        assertTrue(result.reasonCodes().contains("INSUFFICIENT_PROVENANCE"));
    }

    @Test
    void paymentFailureDoesNotCreateSubstantiveIneligibility() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-payment",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.PAYMENT),
                FactObservation.ObservationDimension.PAYMENT,
                false);
        EvidenceObservation observation = observation(
                "obs-payment-failed",
                "payment-failure",
                EvidenceDimension.PAYMENT,
                EvidenceCheckStatus.FAILED_FOR_CHECK);

        NormalizationResult result = normalize(observation, mapping);

        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, result.status());
        assertTrue(result.normalizedObservations().isEmpty());
        assertFalse(result.safeForFactResolution());
    }

    @Test
    void technicalFailureDoesNotCreateSubstantiveIneligibility() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-technical",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.TECHNICAL),
                FactObservation.ObservationDimension.TECHNICAL,
                false);
        EvidenceObservation observation = observation(
                "obs-technical-failed",
                "technical-failure",
                EvidenceDimension.TECHNICAL,
                EvidenceCheckStatus.FAILED_FOR_CHECK);

        NormalizationResult result = normalize(observation, mapping);

        assertEquals(NormalizationStatus.INSUFFICIENT_PROVENANCE, result.status());
        assertTrue(result.normalizedObservations().isEmpty());
        assertFalse(result.safeForFactResolution());
    }

    @Test
    void missingEvidenceDoesNotCreateNegativeSubstantiveFact() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-substantive",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);

        NormalizationResult result = normalize(List.of(), mapping);

        assertTrue(result.normalizedObservations().isEmpty());
        assertFalse(result.safeForFactResolution());
    }

    @Test
    void emptyAllowedDimensionsWithSubstantiveOutputIsBlocked() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-empty-to-substantive",
                FactKey.LAND_RECORD,
                Set.of(),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        EvidenceObservation observation = observation(
                "obs-admin",
                "administrative-record",
                EvidenceDimension.ADMINISTRATIVE,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);

        NormalizationResult result = normalize(observation, mapping);

        assertBlockedDimension(result);
    }

    @Test
    void blockedResultsHaveNoObservationsAndReason() {
        assertBlockedDimension(normalize(
                observation(
                        "obs-admin",
                        "administrative-record",
                        EvidenceDimension.ADMINISTRATIVE,
                        EvidenceCheckStatus.VERIFIED_FOR_CHECK),
                mapping(
                        "mapping-admin-to-substantive",
                        FactKey.LAND_RECORD,
                        Set.of(EvidenceDimension.ADMINISTRATIVE),
                        FactObservation.ObservationDimension.SUBSTANTIVE,
                        false)));
        assertBlockedDimension(normalize(
                observation(
                        "obs-payment",
                        "payment-record",
                        EvidenceDimension.PAYMENT,
                        EvidenceCheckStatus.VERIFIED_FOR_CHECK),
                mapping(
                        "mapping-payment-to-substantive",
                        FactKey.LAND_RECORD,
                        Set.of(EvidenceDimension.PAYMENT),
                        FactObservation.ObservationDimension.SUBSTANTIVE,
                        false)));
        assertBlockedDimension(normalize(
                observation(
                        "obs-technical",
                        "technical-record",
                        EvidenceDimension.TECHNICAL,
                        EvidenceCheckStatus.VERIFIED_FOR_CHECK),
                mapping(
                        "mapping-technical-to-substantive",
                        FactKey.LAND_RECORD,
                        Set.of(EvidenceDimension.TECHNICAL),
                        FactObservation.ObservationDimension.SUBSTANTIVE,
                        false)));
    }

    @Test
    void invalidSubstantiveOutputMappingsFailGovernanceAndPinValidation() {
        EvidenceToFactMapping administrativeInput = mapping(
                "mapping-admin-to-substantive",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.ADMINISTRATIVE),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        EvidenceToFactMapping paymentInput = mapping(
                "mapping-payment-to-substantive",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.PAYMENT),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        EvidenceToFactMapping technicalInput = mapping(
                "mapping-technical-to-substantive",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.TECHNICAL),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        EvidenceToFactMapping emptyAllowed = mapping(
                "mapping-empty-to-substantive",
                FactKey.LAND_RECORD,
                Set.of(),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        MappingGovernance governance = new MappingGovernance();
        NormalizationContext context = pinnedContext();

        for (EvidenceToFactMapping invalidMapping : List.of(
                administrativeInput, paymentInput, technicalInput, emptyAllowed)) {
            assertFalse(governance.isStructurallyValid(invalidMapping));
            assertFalse(governance.isUsable(invalidMapping, context));
            assertEquals(
                    PinValidationResult.MAPPING_NOT_USABLE,
                    new EvidenceToFactNormalizer().validatePin(pin(invalidMapping), invalidMapping, context));
        }
    }

    @Test
    void validNonSubstantiveMappingsRemainGovernanceAndPinValid() {
        MappingGovernance governance = new MappingGovernance();
        NormalizationContext context = pinnedContext();

        for (EvidenceDimension dimension : List.of(
                EvidenceDimension.ADMINISTRATIVE,
                EvidenceDimension.PAYMENT,
                EvidenceDimension.TECHNICAL)) {
            EvidenceToFactMapping mapping = mapping(
                    "mapping-" + dimension.name().toLowerCase(),
                    FactKey.LAND_RECORD,
                    Set.of(dimension),
                    outputDimensionFor(dimension),
                    false);
            assertTrue(governance.isStructurallyValid(mapping));
            assertTrue(governance.isUsable(mapping, context));
            assertEquals(
                    PinValidationResult.VALID,
                    new EvidenceToFactNormalizer().validatePin(pin(mapping), mapping, context));
        }
    }

    @Test
    void validSubstantiveMappingRemainsGovernanceAndPinValid() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-substantive",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        MappingGovernance governance = new MappingGovernance();
        NormalizationContext context = pinnedContext();

        assertTrue(governance.isStructurallyValid(mapping));
        assertTrue(governance.isUsable(mapping, context));
        assertEquals(
                PinValidationResult.VALID,
                new EvidenceToFactNormalizer().validatePin(pin(mapping), mapping, context));
    }

    @Test
    void validSubstantiveInputNonSubstantiveOutputMappingRemainsGovernanceAndPinValid() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-substantive-to-technical",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                FactObservation.ObservationDimension.TECHNICAL,
                false);
        MappingGovernance governance = new MappingGovernance();
        NormalizationContext context = pinnedContext();

        assertTrue(governance.isStructurallyValid(mapping));
        assertTrue(governance.isUsable(mapping, context));
        assertEquals(
                PinValidationResult.VALID,
                new EvidenceToFactNormalizer().validatePin(pin(mapping), mapping, context));
    }

    @Test
    void repeatedNormalizationOfInvalidMappingIsDeterministic() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-admin-to-substantive",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.ADMINISTRATIVE),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        EvidenceObservation observation = observation(
                "obs-admin",
                "administrative-record",
                EvidenceDimension.ADMINISTRATIVE,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);

        NormalizationResult first = normalize(observation, mapping);
        NormalizationResult second = normalize(observation, mapping);

        assertBlockedDimension(first);
        assertEquals(first.status(), second.status());
        assertEquals(first.reasonCodes(), second.reasonCodes());
        assertEquals(first.normalizedObservations(), second.normalizedObservations());
        assertEquals(first.safeForFactResolution(), second.safeForFactResolution());
    }

    @Test
    void mixedObservationsCannotCausePartialSubstantivePromotionThroughInvalidMapping() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-mixed-invalid",
                FactKey.LAND_RECORD,
                Set.of(EvidenceDimension.SUBSTANTIVE, EvidenceDimension.ADMINISTRATIVE),
                FactObservation.ObservationDimension.SUBSTANTIVE,
                false);
        EvidenceObservation substantive = observation(
                "obs-substantive",
                "substantive-record",
                EvidenceDimension.SUBSTANTIVE,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);
        EvidenceObservation administrative = observation(
                "obs-administrative",
                "administrative-record",
                EvidenceDimension.ADMINISTRATIVE,
                EvidenceCheckStatus.VERIFIED_FOR_CHECK);

        NormalizationResult result = normalize(List.of(substantive, administrative), mapping);

        assertBlockedDimension(result);
    }

    private static void assertBlockedDimension(NormalizationResult result) {
        assertEquals(NormalizationStatus.BLOCKED, result.status());
        assertTrue(result.normalizedObservations().isEmpty());
        assertFalse(result.safeForFactResolution());
        assertTrue(result.reasonCodes().contains("INVALID_MAPPING_DIMENSION"));
    }

    private static NormalizationContext pinnedContext() {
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

    private static AssessmentPin pin(EvidenceToFactMapping mapping) {
        return new AssessmentPin(
                mapping.mappingId(),
                mapping.mappingVersion(),
                mapping.release().releaseReference(),
                mapping.release().releaseVersion(),
                Optional.of("assessment-1"),
                "normalizer-v1");
    }

    private static FactObservation.ObservationDimension outputDimensionFor(EvidenceDimension dimension) {
        return FactObservation.ObservationDimension.valueOf(dimension.name());
    }

    private static EvidenceToFactMapping mapping(
            String mappingId,
            FactKey factKey,
            Set<EvidenceDimension> allowedDimensions,
            FactObservation.ObservationDimension outputDimension,
            boolean requiresProvenanceComplete) {
        return new EvidenceToFactMapping(
                mappingId,
                "mapping-v1",
                "land-route",
                Set.of("check-1"),
                EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                allowedDimensions,
                false,
                requiresProvenanceComplete,
                null,
                false,
                Optional.empty(),
                false,
                false,
                factKey,
                outputDimension,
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

    private static EvidenceObservation observation(
            String id,
            String claim,
            EvidenceDimension dimension,
            EvidenceCheckStatus checkStatus) {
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
                        BASE,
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
                        checkStatus,
                        new EvidenceSubjectReference("subject-1"),
                        "scope",
                        BASE,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        List.of(new VersionReference("source-" + id, "v1")))),
                List.of(),
                new EvidenceProvenance(
                        Optional.empty(),
                        Optional.of(BASE),
                        Optional.of(BASE),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of("locator-" + id),
                        Optional.empty(),
                        Optional.empty()),
                ProvenanceAssessment.notAssessed(),
                BASE,
                Optional.of(BASE),
                Optional.of(END),
                List.of());
    }

    private static NormalizationResult normalize(
            EvidenceObservation observation,
            EvidenceToFactMapping mapping) {
        return normalize(List.of(observation), mapping);
    }

    private static NormalizationResult normalize(
            List<EvidenceObservation> observations,
            EvidenceToFactMapping mapping) {
        return new EvidenceToFactNormalizer()
                .normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                        observations,
                        Set.of(mapping.outputFactKey()),
                        context(),
                        List.of(mapping)))
                .get(0);
    }

    private static NormalizationContext context() {
        return new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                BASE,
                "KA",
                "scope",
                "normalizer-v1",
                Optional.empty(),
                Optional.empty(),
                Optional.of("assessment-1"));
    }

    private static void assertNonSubstantivePreserved(
            NormalizationResult result,
            String evidenceId,
            FactObservation.ObservationDimension expectedDimension,
            String expectedMappingId) {
        assertEquals(1, result.normalizedObservations().size());
        NormalizedFactObservation normalized = result.normalizedObservations().get(0);
        assertEquals(expectedDimension, normalized.factObservation().dimension());
        assertNotEquals(FactObservation.ObservationDimension.SUBSTANTIVE, normalized.factObservation().dimension());
        assertFalse(result.safeForFactResolution());
        assertEquals(evidenceId, normalized.evidenceObservationId());
        assertEquals(expectedMappingId, normalized.mappingId());
        assertEquals("mapping-v1", normalized.mappingVersion());
        assertEquals("release-1", result.releaseReference());
        assertEquals(List.of("check-1"), normalized.supportingCheckIds());
        assertEquals(List.of("source-" + evidenceId), normalized.factObservation().evidenceReferences());
        assertEquals(List.of("locator-" + evidenceId), normalized.factObservation().sourceReferences());
    }

    private static void assertNoSubstantiveFact(NormalizationResult result) {
        assertFalse(result.safeForFactResolution());
        assertTrue(result.normalizedObservations().stream()
                .allMatch(item -> item.factObservation().dimension() != FactObservation.ObservationDimension.SUBSTANTIVE));
    }
}