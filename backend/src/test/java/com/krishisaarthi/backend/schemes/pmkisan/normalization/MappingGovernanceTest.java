package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceCheckStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceDimension;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MappingGovernanceTest {

    @Test
    void activeApprovedMappingWithinPeriodIsUsable() {
        EvidenceToFactMapping mapping = activeMapping();
        NormalizationContext context = context(LocalDate.of(2026, 6, 1));
        MappingGovernance governance = new MappingGovernance();
        assertTrue(governance.isUsable(mapping, context));
    }

    @Test
    void draftMappingIsNotUsable() {
        EvidenceToFactMapping mapping = lifecycleMapping(MappingLifecycle.DRAFT);
        NormalizationContext context = context(LocalDate.of(2026, 6, 1));
        MappingGovernance governance = new MappingGovernance();
        assertFalse(governance.isUsable(mapping, context));
        assertFalse(governance.isActive(mapping));
    }

    @Test
    void reviewedButNotApprovedMappingIsNotUsable() {
        EvidenceToFactMapping mapping = lifecycleMapping(MappingLifecycle.REVIEWED);
        NormalizationContext context = context(LocalDate.of(2026, 6, 1));
        MappingGovernance governance = new MappingGovernance();
        assertFalse(governance.isUsable(mapping, context));
        assertFalse(governance.isApproved(mapping));
        assertFalse(governance.isActive(mapping));
    }

    @Test
    void approvedButNotActiveMappingIsNotUsable() {
        EvidenceToFactMapping mapping = lifecycleMapping(MappingLifecycle.APPROVED);
        NormalizationContext context = context(LocalDate.of(2026, 6, 1));
        MappingGovernance governance = new MappingGovernance();
        assertTrue(governance.isApproved(mapping));
        assertFalse(governance.isActive(mapping));
        assertFalse(governance.isUsable(mapping, context));
    }

    @Test
    void activeButNotYetEffectiveMappingIsNotUsable() {
        EvidenceToFactMapping mapping = activeMapping(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31));
        NormalizationContext context = context(LocalDate.of(2026, 6, 1));
        MappingGovernance governance = new MappingGovernance();
        assertFalse(governance.isUsable(mapping, context));
    }

    @Test
    void expiredMappingIsNotUsable() {
        EvidenceToFactMapping mapping = activeMapping(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 31));
        NormalizationContext context = context(LocalDate.of(2026, 6, 1));
        MappingGovernance governance = new MappingGovernance();
        assertFalse(governance.isUsable(mapping, context));
    }

    @Test
    void supersededMappingIsNotUsable() {
        EvidenceToFactMapping mapping = supersededMapping();
        NormalizationContext context = context(LocalDate.of(2026, 6, 1));
        MappingGovernance governance = new MappingGovernance();
        assertFalse(governance.isUsable(mapping, context));
        assertTrue(mapping.isSuperseded());
    }

    @Test
    void revokedMappingIsNotUsable() {
        EvidenceToFactMapping mapping = revokedMapping();
        NormalizationContext context = context(LocalDate.of(2026, 6, 1));
        MappingGovernance governance = new MappingGovernance();
        assertFalse(governance.isUsable(mapping, context));
        assertTrue(mapping.isRevoked());
    }

    @Test
    void unavailableMappingIsNotUsable() {
        EvidenceToFactMapping mapping = activeMapping();
        mapping = unavailableMapping(mapping);
        NormalizationContext context = context(LocalDate.of(2026, 6, 1));
        MappingGovernance governance = new MappingGovernance();
        assertFalse(governance.isUsable(mapping, context));
    }

    @Test
    void missingReleaseIdentityIsRejectedAtConstruction() {
        assertThrows(IllegalArgumentException.class, () -> mappingWithoutRelease(activeMapping()));
    }

    @Test
    void canActivateRequiresApprovedLifecycle() {
        MappingGovernance governance = new MappingGovernance();
        assertTrue(governance.canActivate(lifecycleMapping(MappingLifecycle.APPROVED)));
        assertFalse(governance.canActivate(lifecycleMapping(MappingLifecycle.DRAFT)));
        assertFalse(governance.canActivate(lifecycleMapping(MappingLifecycle.ACTIVE)));
        assertFalse(governance.canActivate(lifecycleMapping(MappingLifecycle.REVOKED)));
    }

    @Test
    void canSupersedeRejectsAlreadySupersededOrRevoked() {
        MappingGovernance governance = new MappingGovernance();
        assertTrue(governance.canSupersede(lifecycleMapping(MappingLifecycle.ACTIVE)));
        assertFalse(governance.canSupersede(lifecycleMapping(MappingLifecycle.SUPERSEDED)));
        assertFalse(governance.canSupersede(lifecycleMapping(MappingLifecycle.REVOKED)));
        assertFalse(governance.canSupersede(lifecycleMapping(MappingLifecycle.RETIRED)));
    }

    @Test
    void canRevokeRejectsAlreadyRevokedOrRetired() {
        MappingGovernance governance = new MappingGovernance();
        assertTrue(governance.canRevoke(lifecycleMapping(MappingLifecycle.ACTIVE)));
        assertFalse(governance.canRevoke(lifecycleMapping(MappingLifecycle.REVOKED)));
        assertFalse(governance.canRevoke(lifecycleMapping(MappingLifecycle.RETIRED)));
    }

    @Test
    void boundaryEffectiveFromIsUsable() {
        EvidenceToFactMapping mapping = activeMapping(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        NormalizationContext context = context(LocalDate.of(2026, 1, 1));
        MappingGovernance governance = new MappingGovernance();
        assertTrue(governance.isUsable(mapping, context));
    }

    @Test
    void boundaryEffectiveUntilIsUsable() {
        EvidenceToFactMapping mapping = activeMapping(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        NormalizationContext context = context(LocalDate.of(2026, 12, 31));
        MappingGovernance governance = new MappingGovernance();
        assertTrue(governance.isUsable(mapping, context));
    }

    private EvidenceToFactMapping activeMapping() {
        return activeMapping(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
    }

    private EvidenceToFactMapping activeMapping(LocalDate effectiveFrom, LocalDate effectiveTo) {
        return new EvidenceToFactMapping(
                "mapping-1", "mapping-v1", "land-route",
                Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false, false, null, false, Optional.empty(), false, false,
                FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                (o, m, c) -> new EvidenceToFactMapping.ConvertedFact(KnowledgeState.KNOWN, Optional.of("v")),
                "scope", effectiveFrom, effectiveTo,
                MappingLifecycle.ACTIVE, "approval-1", LocalDate.of(2026, 1, 1),
                new MappingRelease("release-1", "release-v1"), true,
                Optional.empty(), Optional.empty());
    }

    private EvidenceToFactMapping lifecycleMapping(MappingLifecycle lifecycle) {
        return new EvidenceToFactMapping(
                "mapping-1", "mapping-v1", "land-route",
                Set.of("check-1"), EvidenceCheckStatus.VERIFIED_FOR_CHECK,
                Set.of(EvidenceDimension.SUBSTANTIVE),
                false, false, null, false, Optional.empty(), false, false,
                FactKey.LAND_RECORD, FactObservation.ObservationDimension.SUBSTANTIVE,
                (o, m, c) -> new EvidenceToFactMapping.ConvertedFact(KnowledgeState.KNOWN, Optional.of("v")),
                "scope", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                lifecycle, lifecycle == MappingLifecycle.APPROVED || lifecycle == MappingLifecycle.ACTIVE ? "approval-1" : "",
                LocalDate.of(2026, 1, 1),
                new MappingRelease("release-1", "release-v1"), true,
                lifecycle == MappingLifecycle.SUPERSEDED ? Optional.of("mapping-v2") : Optional.empty(),
                lifecycle == MappingLifecycle.REVOKED ? Optional.of(LocalDate.of(2026, 6, 1)) : Optional.empty());
    }

    private EvidenceToFactMapping supersededMapping() {
        return new EvidenceToFactMapping(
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
    }

    private EvidenceToFactMapping revokedMapping() {
        return new EvidenceToFactMapping(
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
    }

    private EvidenceToFactMapping unavailableMapping(EvidenceToFactMapping base) {
        return new EvidenceToFactMapping(
                base.mappingId(), base.mappingVersion(), base.sourceEvidenceType(),
                base.requiredCheckIds(), base.requiredCheckStatus(), base.allowedDimensions(),
                base.requiresFreshnessCurrent(), base.requiresProvenanceComplete(), base.requiredContextStatus(),
                base.requiresJurisdiction(), base.requiredJurisdiction(),
                base.requiresCompleteValidityBounds(), base.requiresValidityOnAssessmentDate(),
                base.outputFactKey(), base.outputDimension(), base.conversion(), base.applicabilityScope(),
                base.effectiveFrom(), base.effectiveTo(), base.lifecycle(), base.approvalReference(), base.approvedAt(),
                base.release(), false, base.supersededBy(), base.revokedAt());
    }

    private EvidenceToFactMapping mappingWithoutRelease(EvidenceToFactMapping base) {
        return new EvidenceToFactMapping(
                base.mappingId(), base.mappingVersion(), base.sourceEvidenceType(),
                base.requiredCheckIds(), base.requiredCheckStatus(), base.allowedDimensions(),
                base.requiresFreshnessCurrent(), base.requiresProvenanceComplete(), base.requiredContextStatus(),
                base.requiresJurisdiction(), base.requiredJurisdiction(),
                base.requiresCompleteValidityBounds(), base.requiresValidityOnAssessmentDate(),
                base.outputFactKey(), base.outputDimension(), base.conversion(), base.applicabilityScope(),
                base.effectiveFrom(), base.effectiveTo(), base.lifecycle(), base.approvalReference(), base.approvedAt(),
                new MappingRelease("", ""), base.available(), base.supersededBy(), base.revokedAt());
    }

    private NormalizationContext context(LocalDate assessmentDate) {
        return new NormalizationContext(
                assessmentDate,
                Instant.parse("2026-06-01T00:00:00Z"),
                "KA", "scope", "normalizer-v1",
                Optional.of("mapping-v1"), Optional.of("release-1"), Optional.of("assessment-1"));
    }
}