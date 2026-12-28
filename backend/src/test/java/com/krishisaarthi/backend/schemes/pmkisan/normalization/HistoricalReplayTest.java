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
import com.krishisaarthi.backend.schemes.pmkisan.normalization.EvidenceToFactNormalizer.NormalizationRequest;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistoricalReplayTest {

    @Test
    void replayWithMatchingPinnedArtifactsIsComplete() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = activeMapping();
        List<NormalizationRequest> requests = List.of(
                new NormalizationRequest(
                        List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                        Set.of(FactKey.LAND_RECORD), context, List.of(mapping)));
        List<NormalizationResult> original = new EvidenceToFactNormalizer().normalize(requests.get(0));
        HistoricalReplay replay = new HistoricalReplay();
        ReplayResult result = replay.replay(
                "assessment-1", "mapping-v1", Instant.parse("2026-01-01T00:00:00Z"),
                original, new EvidenceToFactNormalizer(), context, requests, true);
        assertEquals(ReplayStatus.COMPLETE, result.status());
        assertEquals("assessment-1", result.assessmentReference());
        assertEquals("mapping-v1", result.originalMappingVersion());
        assertEquals("mapping-v1", result.replayedMappingVersion());
        assertEquals(1, result.results().size());
    }

    @Test
    void replaySubstitutingCurrentMappingIsNotReproducible() {
        NormalizationContext context = context("mapping-v2");
        EvidenceToFactMapping mapping = activeMapping();
        List<NormalizationRequest> requests = List.of(
                new NormalizationRequest(
                        List.of(observation("obs-1", EvidenceCheckStatus.VERIFIED_FOR_CHECK)),
                        Set.of(FactKey.LAND_RECORD), context, List.of(mapping)));
        List<NormalizationResult> original = List.of();
        HistoricalReplay replay = new HistoricalReplay();
        ReplayResult result = replay.replay(
                "assessment-1", "mapping-v1", Instant.parse("2026-01-01T00:00:00Z"),
                original, new EvidenceToFactNormalizer(), context, requests, true);
        assertEquals(ReplayStatus.NOT_REPRODUCIBLE, result.status());
        assertEquals("mapping-v2", result.replayedMappingVersion());
        assertFalse(result.reasons().isEmpty());
    }

    @Test
    void replayWithMissingHistoricalArtifactsIsNotReproducible() {
        NormalizationContext context = context("mapping-v1");
        HistoricalReplay replay = new HistoricalReplay();
        ReplayResult result = replay.replay(
                "assessment-1", "mapping-v1", Instant.parse("2026-01-01T00:00:00Z"),
                List.of(), new EvidenceToFactNormalizer(), context, List.of(), false);
        assertEquals(ReplayStatus.NOT_REPRODUCIBLE, result.status());
        assertTrue(result.reasons().stream().anyMatch(r -> r.contains("HISTORICAL_ARTIFACTS_UNAVAILABLE")));
    }

    @Test
    void replayDoesNotSilentlySubstituteMissingArtifacts() {
        NormalizationContext context = context("mapping-v1");
        EvidenceToFactMapping mapping = activeMapping();
        List<NormalizationRequest> requests = List.of(
                new NormalizationRequest(
                        List.of(),
                        Set.of(FactKey.LAND_RECORD), context, List.of(mapping)));
        List<NormalizationResult> original = List.of();
        HistoricalReplay replay = new HistoricalReplay();
        ReplayResult result = replay.replay(
                "assessment-1", "mapping-v1", Instant.parse("2026-01-01T00:00:00Z"),
                original, new EvidenceToFactNormalizer(), context, requests, false);
        assertEquals(ReplayStatus.NOT_REPRODUCIBLE, result.status());
        assertTrue(result.results().isEmpty());
    }

    @Test
    void replayRequiresAllFields() {
        HistoricalReplay replay = new HistoricalReplay();
        assertThrows(IllegalArgumentException.class, () -> replay.replay(
                null, "mapping-v1", Instant.parse("2026-01-01T00:00:00Z"),
                List.of(), new EvidenceToFactNormalizer(), context("mapping-v1"), List.of(), true));
    }

    private NormalizationContext context(String mappingVersion) {
        return new NormalizationContext(
                LocalDate.of(2026, 1, 1),
                Instant.parse("2026-01-01T00:00:00Z"),
                "KA", "scope", "normalizer-v1",
                Optional.of(mappingVersion), Optional.of("release-1"), Optional.of("assessment-1"));
    }

    private EvidenceToFactMapping activeMapping() {
        return new EvidenceToFactMapping(
                "mapping-1", "mapping-v1", "land-route",
                Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false, false, null, false, Optional.empty(), false, false,
                FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                (o, m, c) -> new EvidenceToFactMapping.ConvertedFact(KnowledgeState.KNOWN, Optional.of("v")),
                "scope", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                MappingLifecycle.ACTIVE, "approval-1", LocalDate.of(2026, 1, 1),
                new MappingRelease("release-1", "release-v1"), true,
                Optional.empty(), Optional.empty());
    }

    private EvidenceObservation observation(String id, EvidenceCheckStatus status) {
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
                ProvenanceAssessment.notAssessed(),
                Instant.parse("2026-01-01T00:00:00Z"),
                Optional.empty(),
                Optional.empty(),
                List.of());
    }
}
