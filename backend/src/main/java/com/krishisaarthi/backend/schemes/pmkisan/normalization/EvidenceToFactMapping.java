package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceCheckStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceDimension;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ObservationContext;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ObservationContextStatus;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** A governed evidence-to-fact mapping definition. Existence does not imply usability. */
public record EvidenceToFactMapping(
        String mappingId,
        String mappingVersion,
        String sourceEvidenceType,
        Set<String> requiredCheckIds,
        EvidenceCheckStatus requiredCheckStatus,
        Set<EvidenceDimension> allowedDimensions,
        boolean requiresFreshnessCurrent,
        boolean requiresProvenanceComplete,
        ObservationContextStatus requiredContextStatus,
        boolean requiresJurisdiction,
        Optional<String> requiredJurisdiction,
        boolean requiresCompleteValidityBounds,
        boolean requiresValidityOnAssessmentDate,
        FactKey outputFactKey,
        com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation.ObservationDimension outputDimension,
        EvidenceToFactConversion conversion,
        String applicabilityScope,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        MappingLifecycle lifecycle,
        String approvalReference,
        LocalDate approvedAt,
        MappingRelease release,
        boolean available,
        Optional<String> supersededBy,
        Optional<LocalDate> revokedAt) {

    public EvidenceToFactMapping {
        require(mappingId, "mappingId");
        require(mappingVersion, "mappingVersion");
        require(sourceEvidenceType, "sourceEvidenceType");
        requiredCheckIds = Set.copyOf(requireNonNull(requiredCheckIds, "requiredCheckIds"));
        requireNonNull(requiredCheckStatus, "requiredCheckStatus");
        allowedDimensions = Set.copyOf(requireNonNull(allowedDimensions, "allowedDimensions"));
        if (requiredJurisdiction == null) {
            requiredJurisdiction = Optional.empty();
        }
        if (requiresJurisdiction && requiredJurisdiction.isEmpty()) {
            throw new IllegalArgumentException("requiresJurisdiction mapping requires a jurisdiction");
        }
        requireNonNull(outputFactKey, "outputFactKey");
        requireNonNull(outputDimension, "outputDimension");
        requireNonNull(conversion, "conversion");
        require(applicabilityScope, "applicabilityScope");
        requireNonNull(effectiveFrom, "effectiveFrom");
        requireNonNull(effectiveTo, "effectiveTo");
        if (effectiveTo.isBefore(effectiveFrom)) {
            throw new IllegalArgumentException("Invalid mapping effective period");
        }
        requireNonNull(lifecycle, "lifecycle");
        if (lifecycle == MappingLifecycle.APPROVED || lifecycle == MappingLifecycle.ACTIVE) {
            require(approvalReference, "approvalReference");
            requireNonNull(approvedAt, "approvedAt");
        } else {
            if (approvalReference != null && approvalReference.isBlank()) {
                approvalReference = null;
            }
        }
        requireNonNull(release, "release");
        if (supersededBy == null) {
            supersededBy = Optional.empty();
        }
        if (revokedAt == null) {
            revokedAt = Optional.empty();
        }
        if (lifecycle == MappingLifecycle.SUPERSEDED && supersededBy.isEmpty()) {
            throw new IllegalArgumentException("SUPERSEDED mapping must reference the superseding version");
        }
        if (lifecycle == MappingLifecycle.REVOKED && revokedAt.isEmpty()) {
            throw new IllegalArgumentException("REVOKED mapping must record a revocation date");
        }
    }

    /** Whether this mapping may be used for normalization in the given context. */
    public boolean usable(NormalizationContext context) {
        requireNonNull(context, "context");
        if (lifecycle != MappingLifecycle.ACTIVE) {
            return false;
        }
        if (!available) {
            return false;
        }
        if (!applicabilityScope.equals(context.scope())) {
            return false;
        }
        if (supersededBy.isPresent()) {
            return false;
        }
        if (revokedAt.isPresent()) {
            return false;
        }
        LocalDate assessment = context.assessmentDate();
        if (approvedAt.isAfter(assessment)) {
            return false;
        }
        if (assessment.isBefore(effectiveFrom) || assessment.isAfter(effectiveTo)) {
            return false;
        }
        if (release.releaseReference().isBlank() || release.releaseVersion().isBlank()) {
            return false;
        }
        if (context.pinnedReleaseReference().isPresent()
                && !context.pinnedReleaseReference().get().equals(release.releaseReference())) {
            return false;
        }
        return context.pinnedMappingVersion()
                .map(v -> v.equals(mappingVersion))
                .orElse(true);
    }

    /** Whether this mapping has been superseded by a newer version. */
    public boolean isSuperseded() {
        return lifecycle == MappingLifecycle.SUPERSEDED || supersededBy.isPresent();
    }

    /** Whether this mapping has been revoked. */
    public boolean isRevoked() {
        return lifecycle == MappingLifecycle.REVOKED || revokedAt.isPresent();
    }

    @FunctionalInterface
    public interface EvidenceToFactConversion {
        ConvertedFact convert(
                com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceObservation observation,
                EvidenceToFactMapping mapping,
                NormalizationContext context);
    }

    public record ConvertedFact(
            com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState state,
            java.util.Optional<Object> value) {
        public ConvertedFact {
            requireNonNull(state, "state");
            requireNonNull(value, "value");
            if ((state == com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState.KNOWN) != value.isPresent()) {
                throw new IllegalArgumentException("Only a KNOWN converted fact may carry a value");
            }
        }
    }

    private static <T> T requireNonNull(T value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value;
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}