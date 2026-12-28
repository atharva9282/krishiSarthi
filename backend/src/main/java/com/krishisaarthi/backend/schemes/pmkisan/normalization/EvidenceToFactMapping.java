package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceCheckStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceDimension;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ObservationContext;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ObservationContextStatus;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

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
        boolean approved,
        String approvalReference,
        String lifecycle,
        LocalDate approvedAt,
        String releaseReference,
        String releaseVersion) {

    public EvidenceToFactMapping {
        require(mappingId, "mappingId");
        require(mappingVersion, "mappingVersion");
        require(sourceEvidenceType, "sourceEvidenceType");
        requiredCheckIds = Set.copyOf(Objects.requireNonNull(requiredCheckIds, "requiredCheckIds"));
        Objects.requireNonNull(requiredCheckStatus, "requiredCheckStatus");
        allowedDimensions = Set.copyOf(Objects.requireNonNull(allowedDimensions, "allowedDimensions"));
        Objects.requireNonNull(requiredJurisdiction, "requiredJurisdiction");
        Objects.requireNonNull(outputFactKey, "outputFactKey");
        Objects.requireNonNull(outputDimension, "outputDimension");
        Objects.requireNonNull(conversion, "conversion");
        require(applicabilityScope, "applicabilityScope");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(effectiveTo, "effectiveTo");
        if (effectiveTo.isBefore(effectiveFrom)) {
            throw new IllegalArgumentException("Invalid mapping effective period");
        }
        require(lifecycle, "lifecycle");
        Objects.requireNonNull(approvedAt, "approvedAt");
        require(releaseReference, "releaseReference");
        require(releaseVersion, "releaseVersion");
        if (approved && (approvalReference == null || approvalReference.isBlank())) {
            throw new IllegalArgumentException("Approved mapping requires an approval reference");
        }
    }

    public boolean usable(NormalizationContext context) {
        Objects.requireNonNull(context, "context");
        if (!approved || !"ACTIVE".equals(lifecycle)) {
            return false;
        }
        if (approvalReference == null || approvalReference.isBlank()) {
            return false;
        }
        if (approvedAt.isAfter(context.assessmentDate())) {
            return false;
        }
        if (context.assessmentDate().isBefore(effectiveFrom)
                || context.assessmentDate().isAfter(effectiveTo)) {
            return false;
        }
        if (releaseReference.isBlank() || releaseVersion.isBlank()) {
            return false;
        }
        if (requiresJurisdiction() && requiredJurisdiction().filter(v -> !v.equals(context.jurisdiction())).isPresent()) {
            return false;
        }
        return context.pinnedMappingVersion().map(v -> v.equals(mappingVersion)).orElse(true);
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
            Objects.requireNonNull(state, "state");
            Objects.requireNonNull(value, "value");
            if ((state == com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState.KNOWN) != value.isPresent()) {
                throw new IllegalArgumentException("Only a KNOWN converted fact may carry a value");
            }
        }
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}
