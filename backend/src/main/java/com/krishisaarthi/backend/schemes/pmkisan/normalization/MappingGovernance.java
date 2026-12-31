package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceDimension;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation;

/** Governance validation and lifecycle transitions for evidence-to-fact mappings. */
public final class MappingGovernance {

    MappingGovernance() {
    }

    private static EvidenceToFactMapping requireMapping(EvidenceToFactMapping mapping) {
        if (mapping == null) {
            throw new IllegalArgumentException("mapping is required");
        }
        return mapping;
    }

    private static boolean hasInvalidSubstantiveOutputDimension(EvidenceToFactMapping mapping) {
        if (mapping.outputDimension() != FactObservation.ObservationDimension.SUBSTANTIVE) {
            return false;
        }
        return mapping.allowedDimensions().isEmpty()
                || mapping.allowedDimensions().stream()
                        .anyMatch(dimension -> dimension != EvidenceDimension.SUBSTANTIVE);
    }

    /** Structural validity: all required fields present and internally consistent. */
    public boolean isStructurallyValid(EvidenceToFactMapping mapping) {
        requireMapping(mapping);
        if (hasInvalidSubstantiveOutputDimension(mapping)) {
            return false;
        }
        try {
            mapping.mappingId();
            mapping.mappingVersion();
            mapping.sourceEvidenceType();
            mapping.requiredCheckIds();
            mapping.requiredCheckStatus();
            mapping.allowedDimensions();
            mapping.outputFactKey();
            mapping.outputDimension();
            mapping.conversion();
            mapping.applicabilityScope();
            mapping.effectiveFrom();
            mapping.effectiveTo();
            mapping.lifecycle();
            mapping.approvalReference();
            mapping.approvedAt();
            mapping.release();
            mapping.available();
            mapping.supersededBy();
            mapping.revokedAt();
            return true;
        } catch (NullPointerException | IllegalArgumentException e) {
            return false;
        }
    }

    /** A mapping is approved when its lifecycle is APPROVED or ACTIVE and it carries an approval reference. */
    public boolean isApproved(EvidenceToFactMapping mapping) {
        requireMapping(mapping);
        return (mapping.lifecycle() == MappingLifecycle.APPROVED
                || mapping.lifecycle() == MappingLifecycle.ACTIVE)
                && mapping.approvalReference() != null
                && !mapping.approvalReference().isBlank()
                && mapping.approvedAt() != null;
    }

    /** A mapping is active when its lifecycle is ACTIVE. Approval does not imply activation. */
    public boolean isActive(EvidenceToFactMapping mapping) {
        requireMapping(mapping);
        return mapping.lifecycle() == MappingLifecycle.ACTIVE;
    }

    /** Whether a mapping may be activated: it must be APPROVED and carry an approval reference and date. */
    public boolean canActivate(EvidenceToFactMapping mapping) {
        requireMapping(mapping);
        return mapping.lifecycle() == MappingLifecycle.APPROVED && isApproved(mapping);
    }

    /** Whether a mapping may be superseded: it must be an active/approved mapping and not terminal. */
    public boolean canSupersede(EvidenceToFactMapping mapping) {
        requireMapping(mapping);
        MappingLifecycle l = mapping.lifecycle();
        return (l == MappingLifecycle.APPROVED || l == MappingLifecycle.ACTIVE)
                && l != MappingLifecycle.SUPERSEDED
                && l != MappingLifecycle.REVOKED
                && l != MappingLifecycle.RETIRED;
    }

    /** Whether a mapping may be revoked: it must be an active/approved mapping and not terminal. */
    public boolean canRevoke(EvidenceToFactMapping mapping) {
        requireMapping(mapping);
        MappingLifecycle l = mapping.lifecycle();
        return (l == MappingLifecycle.APPROVED || l == MappingLifecycle.ACTIVE)
                && l != MappingLifecycle.REVOKED
                && l != MappingLifecycle.RETIRED;
    }

    /** Usable for normalization: ACTIVE, approved, available, not superseded/revoked, within effective period, release present. */
    public boolean isUsable(EvidenceToFactMapping mapping, NormalizationContext context) {
        requireMapping(mapping);
        if (context == null) {
            throw new IllegalArgumentException("context is required");
        }
        if (!isStructurallyValid(mapping)) {
            return false;
        }
        return mapping.usable(context);
    }
}