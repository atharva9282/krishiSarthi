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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizationJurisdictionTest {

    private static final Instant BASE = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant END = Instant.parse("2026-12-31T23:59:59Z");

    @Test
    void jurisdictionMismatchBlocksSingleMappingAndRetainsMetadata() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-ka",
                "mapping-v1",
                "release-1",
                "scope",
                true,
                Optional.of("KA"));
        NormalizationContext context = context("MH", "scope");
        EvidenceObservation observation = observation(
                "obs-1",
                "value-1",
                "subject-1",
                "locator-obs-1",
                "src-check-1");

        NormalizationResult result = normalize(observation, mapping, context);

        assertEquals(NormalizationStatus.BLOCKED, result.status());
        assertTrue(result.normalizedObservations().isEmpty());
        assertFalse(result.safeForFactResolution());
        assertEquals(List.of("BLOCKED"), result.reasonCodes());
        assertEquals("mapping-v1", result.mappingVersion());
        assertEquals("release-1", result.releaseReference());
        assertEquals(List.of("obs-1"), result.evidenceReferences());
        assertEquals(List.of("locator-obs-1", "src-check-1"), result.sourceReferences());
        assertTrue(result.conflictReferences().isEmpty());
    }

    @Test
    void arbitraryMHTextDoesNotOverrideExplicitKAContext() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-ka",
                "mapping-v1",
                "release-1",
                "MH-scope",
                true,
                Optional.of("KA"));
        NormalizationContext context = context("KA", "MH-scope");
        EvidenceObservation observation = observation(
                "obs-1",
                "land-record-MH",
                "subject-MH",
                "locator-MH",
                "source-MH");

        NormalizationResult result = normalize(observation, mapping, context);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.safeForFactResolution());
        assertEquals(1, result.normalizedObservations().size());
        NormalizedFactObservation normalized = result.normalizedObservations().get(0);
        assertEquals("land-record-MH", normalized.factObservation().value().orElseThrow());
        assertEquals("subject-MH", normalized.factObservation().factReference());
        assertEquals(List.of("locator-MH"), normalized.factObservation().sourceReferences());
        assertEquals(List.of("source-MH"), normalized.factObservation().evidenceReferences());
        assertEquals(Optional.of("KA"), normalized.factObservation().jurisdiction());
        assertEquals("mapping-ka", normalized.mappingId());
        assertEquals("mapping-v1", normalized.mappingVersion());
    }

    @Test
    void arbitraryKATextDoesNotOverrideExplicitMHContext() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-mh",
                "mapping-v2",
                "release-2",
                "KA-scope",
                true,
                Optional.of("MH"));
        NormalizationContext context = context("MH", "KA-scope");
        EvidenceObservation observation = observation(
                "obs-1",
                "land-record-KA",
                "subject-KA",
                "locator-KA",
                "source-KA");

        NormalizationResult result = normalize(observation, mapping, context);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.safeForFactResolution());
        assertEquals(1, result.normalizedObservations().size());
        NormalizedFactObservation normalized = result.normalizedObservations().get(0);
        assertEquals("land-record-KA", normalized.factObservation().value().orElseThrow());
        assertEquals("subject-KA", normalized.factObservation().factReference());
        assertEquals(List.of("locator-KA"), normalized.factObservation().sourceReferences());
        assertEquals(List.of("source-KA"), normalized.factObservation().evidenceReferences());
        assertEquals(Optional.of("MH"), normalized.factObservation().jurisdiction());
        assertEquals("mapping-mh", normalized.mappingId());
        assertEquals("mapping-v2", normalized.mappingVersion());
    }

    @Test
    void separateJurisdictionRequestsDoNotCrossContaminate() {
        EvidenceToFactMapping kaMapping = mapping(
                "mapping-ka",
                "mapping-v1",
                "release-1",
                "scope",
                true,
                Optional.of("KA"));
        EvidenceToFactMapping mhMapping = mapping(
                "mapping-mh",
                "mapping-v2",
                "release-2",
                "scope",
                true,
                Optional.of("MH"));
        NormalizationContext kaContext = context("KA", "scope");
        NormalizationContext mhContext = context("MH", "scope");
        EvidenceObservation kaObservation = observation(
                "obs-ka",
                "ka-value",
                "subject-ka",
                "locator-ka",
                "src-ka");
        EvidenceObservation mhObservation = observation(
                "obs-mh",
                "mh-value",
                "subject-mh",
                "locator-mh",
                "src-mh");

        NormalizationResult kaResult = normalize(kaObservation, kaMapping, kaContext);
        NormalizationResult mhResult = normalize(mhObservation, mhMapping, mhContext);

        assertEquals(NormalizationStatus.SUCCESS, kaResult.status());
        assertEquals(NormalizationStatus.SUCCESS, mhResult.status());
        assertTrue(kaResult.safeForFactResolution());
        assertTrue(mhResult.safeForFactResolution());
        assertNotEquals(kaResult, mhResult);

        NormalizedFactObservation kaNormalized = kaResult.normalizedObservations().get(0);
        NormalizedFactObservation mhNormalized = mhResult.normalizedObservations().get(0);

        assertEquals(Optional.of("KA"), kaNormalized.factObservation().jurisdiction());
        assertEquals(Optional.of("MH"), mhNormalized.factObservation().jurisdiction());
        assertEquals("mapping-ka", kaNormalized.mappingId());
        assertEquals("mapping-v1", kaNormalized.mappingVersion());
        assertEquals("release-1", kaResult.releaseReference());
        assertEquals("mapping-mh", mhNormalized.mappingId());
        assertEquals("mapping-v2", mhNormalized.mappingVersion());
        assertEquals("release-2", mhResult.releaseReference());

        assertEquals(List.of("obs-ka"), kaResult.evidenceReferences());
        assertEquals(List.of("obs-mh"), mhResult.evidenceReferences());
        assertFalse(kaResult.evidenceReferences().contains("obs-mh"));
        assertFalse(mhResult.evidenceReferences().contains("obs-ka"));
    }

    @Test
    void requiredJurisdictionKaWithContextKaSucceeds() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-ka",
                "mapping-v1",
                "release-1",
                "scope",
                true,
                Optional.of("KA"));
        NormalizationContext context = context("KA", "scope");
        EvidenceObservation observation = observation(
                "obs-1",
                "value-1",
                "subject-1",
                "locator-obs-1",
                "src-check-1");

        NormalizationResult result = normalize(observation, mapping, context);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.safeForFactResolution());
        assertEquals(1, result.normalizedObservations().size());
        assertEquals(Optional.of("KA"), result.normalizedObservations().get(0).factObservation().jurisdiction());
        assertEquals("mapping-ka", result.normalizedObservations().get(0).mappingId());
        assertEquals("mapping-v1", result.normalizedObservations().get(0).mappingVersion());
        assertEquals("release-1", result.releaseReference());
    }

    @Test
    void requiresJurisdictionFalseWithPopulatedRequiredJurisdictionDoesNotEnforce() {
        EvidenceToFactMapping mapping = mapping(
                "mapping-no-jurisdiction",
                "mapping-v3",
                "release-3",
                "scope",
                false,
                Optional.of("KA"));
        NormalizationContext context = context("MH", "scope");
        EvidenceObservation observation = observation(
                "obs-1",
                "value-1",
                "subject-1",
                "locator-obs-1",
                "src-check-1");

        NormalizationResult result = normalize(observation, mapping, context);

        assertEquals(NormalizationStatus.SUCCESS, result.status());
        assertTrue(result.safeForFactResolution());
        assertEquals(1, result.normalizedObservations().size());
        assertEquals(Optional.of("MH"), result.normalizedObservations().get(0).factObservation().jurisdiction());
        assertEquals("mapping-no-jurisdiction", result.normalizedObservations().get(0).mappingId());
        assertEquals("mapping-v3", result.normalizedObservations().get(0).mappingVersion());
        assertEquals("release-3", result.releaseReference());
    }

    @Test
    void requiresJurisdictionTrueWithEmptyRequiredJurisdictionIsRejected() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> mapping(
                        "mapping-bad",
                        "mapping-v1",
                        "release-1",
                        "scope",
                        true,
                        Optional.empty()));

        assertTrue(exception.getMessage().contains("jurisdiction"));
    }

    @Test
    void blankOrNullJurisdictionIsRejectedByContextConstructor() {
        assertThrows(IllegalArgumentException.class, () -> new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                BASE,
                "",
                "scope",
                "normalizer-v1",
                Optional.empty(),
                Optional.empty(),
                Optional.of("assessment-1")));

        assertThrows(IllegalArgumentException.class, () -> new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                BASE,
                null,
                "scope",
                "normalizer-v1",
                Optional.empty(),
                Optional.empty(),
                Optional.of("assessment-1")));
    }

    private static NormalizationResult normalize(
            EvidenceObservation observation,
            EvidenceToFactMapping mapping,
            NormalizationContext context) {
        return new EvidenceToFactNormalizer()
                .normalize(new EvidenceToFactNormalizer.NormalizationRequest(
                        List.of(observation),
                        Set.of(FactKey.LAND_RECORD),
                        context,
                        List.of(mapping)))
                .get(0);
    }

    private static EvidenceToFactMapping mapping(
            String mappingId,
            String mappingVersion,
            String releaseReference,
            String applicabilityScope,
            boolean requiresJurisdiction,
            Optional<String> requiredJurisdiction) {
        return new EvidenceToFactMapping(
                mappingId,
                mappingVersion,
                "land-route",
                Set.of("check-1"),
                EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false,
                false,
                null,
                requiresJurisdiction,
                requiredJurisdiction,
                false,
                false,
                FactKey.LAND_RECORD,
                FactObservation.ObservationDimension.SUBSTANTIVE,
                (observation, mappedMapping, ctx) -> new EvidenceToFactMapping.ConvertedFact(
                        KnowledgeState.KNOWN,
                        Optional.of(observation.claimOrFactConcept())),
                applicabilityScope,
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
            String subject,
            String sourceLocator,
            String checkSourceReference) {
        return new EvidenceObservation(
                new EvidenceObservationId(id),
                new EvidenceSubjectReference(subject),
                new VersionReference("evidence", "v1"),
                claim,
                EvidenceDimension.SUBSTANTIVE,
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
                        EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                        new EvidenceSubjectReference(subject),
                        "scope",
                        BASE,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        List.of(new VersionReference(checkSourceReference, "v1")))),
                List.of(),
                new EvidenceProvenance(
                        Optional.empty(),
                        Optional.of(BASE),
                        Optional.of(BASE),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of(sourceLocator),
                        Optional.empty(),
                        Optional.empty()),
                ProvenanceAssessment.notAssessed(),
                BASE,
                Optional.of(Instant.parse("2026-01-01T00:00:00Z")),
                Optional.of(END),
                List.of());
    }

    private static NormalizationContext context(String jurisdiction, String scope) {
        return new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                BASE,
                jurisdiction,
                scope,
                "normalizer-v1",
                Optional.empty(),
                Optional.empty(),
                Optional.of("assessment-1"));
    }
}