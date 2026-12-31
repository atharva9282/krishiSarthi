package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.domain.FactContext;
import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceAvailability;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceCheckStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceDimension;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceObservation;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.FreshnessAssessment;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.FreshnessStatus;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.ProvenanceStatus;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Deterministic, in-memory evidence-to-fact normalizer with explicit pin validation. */
public final class EvidenceToFactNormalizer {

    private final MappingGovernance governance;

    public EvidenceToFactNormalizer() {
        this.governance = new MappingGovernance();
    }

    EvidenceToFactNormalizer(MappingGovernance governance) {
        this.governance = Objects.requireNonNull(governance, "governance");
    }

    public List<NormalizationResult> normalize(NormalizationRequest request) {
        Objects.requireNonNull(request, "request");
        List<EvidenceObservation> observations = request.observations();
        Set<FactKey> requestedFactKeys = request.requestedFactKeys();
        NormalizationContext context = request.context();
        List<EvidenceToFactMapping> mappings = request.mappings();
        Objects.requireNonNull(observations, "observations");
        Objects.requireNonNull(requestedFactKeys, "requestedFactKeys");
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(mappings, "mappings");

        Map<FactKey, List<EvidenceToFactMapping>> mappingsByFactKey = new TreeMap<>(Comparator.comparing(FactKey::name));
        for (EvidenceToFactMapping mapping : mappings) {
            Objects.requireNonNull(mapping, "mapping");
            mappingsByFactKey.computeIfAbsent(mapping.outputFactKey(), ignored -> new ArrayList<>()).add(mapping);
        }

        List<NormalizationResult> results = new ArrayList<>();
        for (FactKey factKey : requestedFactKeys.stream().sorted(Comparator.comparing(FactKey::name)).toList()) {
            results.add(normalizeFactKey(factKey, observations, context, mappingsByFactKey.getOrDefault(factKey, List.of())));
        }
        return List.copyOf(results);
    }

    /**
     * Explicitly validates that a mapping can be used for the given pin and context.
     * Returns the validation result without performing normalization.
     */
    public PinValidationResult validatePin(AssessmentPin pin, EvidenceToFactMapping mapping, NormalizationContext context) {
        requireNonNull(pin, "pin");
        requireNonNull(mapping, "mapping");
        requireNonNull(context, "context");
        if (!pin.mappingId().equals(mapping.mappingId())
                || !pin.mappingVersion().equals(mapping.mappingVersion())) {
            return PinValidationResult.VERSION_MISMATCH;
        }
        if (context.pinnedMappingVersion() != null && context.pinnedMappingVersion().isPresent()
                && !context.pinnedMappingVersion().get().equals(pin.mappingVersion())) {
            return PinValidationResult.VERSION_MISMATCH;
        }
        if (context.pinnedReleaseReference() != null && context.pinnedReleaseReference().isPresent()
                && !context.pinnedReleaseReference().get().equals(pin.releaseReference())) {
            return PinValidationResult.VERSION_MISMATCH;
        }
        if (!pin.matches(mapping.release())) {
            return PinValidationResult.VERSION_MISMATCH;
        }
        if (!mapping.available()) {
            return PinValidationResult.MAPPING_UNAVAILABLE;
        }
        if (mapping.isSuperseded() || mapping.isRevoked()) {
            return PinValidationResult.MAPPING_UNAVAILABLE;
        }
        if (!governance.isUsable(mapping, context)) {
            return PinValidationResult.MAPPING_NOT_USABLE;
        }
        return PinValidationResult.VALID;
    }

    private NormalizationResult normalizeFactKey(
            FactKey factKey,
            List<EvidenceObservation> observations,
            NormalizationContext context,
            List<EvidenceToFactMapping> candidateMappings) {

        if (candidateMappings.isEmpty()) {
            return new NormalizationResult(
                    NormalizationStatus.MISSING_MAPPING,
                    factKey,
                    List.of(),
                    List.of("MISSING_MAPPING"),
                    List.of("No mapping exists for requested fact key " + factKey.name()),
                    context.pinnedMappingVersion().orElse("none"),
                    context.pinnedReleaseReference().orElse("none"),
                    List.of(),
                    List.of(),
                    List.of(),
                    false);
        }

        List<EvidenceToFactMapping> usableMappings = candidateMappings.stream()
                .filter(mapping -> mapping.usable(context))
                .toList();
        if (usableMappings.isEmpty()) {
            return new NormalizationResult(
                    NormalizationStatus.BLOCKED,
                    factKey,
                    List.of(),
                    List.of("MAPPING_NOT_USABLE"),
                    List.of("No usable mapping exists for requested fact key " + factKey.name()),
                    context.pinnedMappingVersion().orElse("none"),
                    context.pinnedReleaseReference().orElse("none"),
                    List.of(),
                    List.of(),
                    List.of(),
                    false);
        }

        List<EvidenceToFactMapping> applicableMappings = usableMappings.stream()
                .filter(mapping -> acceptsAnyObservation(mapping, observations))
                .toList();
        if (applicableMappings.isEmpty()) {
            return new NormalizationResult(
                    NormalizationStatus.UNSUPPORTED_EVIDENCE,
                    factKey,
                    List.of(),
                    List.of("UNSUPPORTED_EVIDENCE"),
                    List.of("No mapping accepts the evidence dimensions for requested fact key " + factKey.name()),
                    context.pinnedMappingVersion().orElse("none"),
                    context.pinnedReleaseReference().orElse("none"),
                    List.of(),
                    List.of(),
                    List.of(),
                    false);
        }

        applicableMappings = preferMatchingOutput(applicableMappings, observations);

        Set<String> usableMappingIds = new TreeSet<>();
        for (EvidenceToFactMapping mapping : applicableMappings) {
            usableMappingIds.add(mapping.mappingId());
        }
        if (usableMappingIds.size() > 1) {
            return new NormalizationResult(
                    NormalizationStatus.AMBIGUOUS_MAPPING,
                    factKey,
                    List.of(),
                    List.of("AMBIGUOUS_MAPPING"),
                    List.of("Multiple usable mappings target fact key " + factKey.name()),
                    context.pinnedMappingVersion().orElse("none"),
                    context.pinnedReleaseReference().orElse("none"),
                    List.of(),
                    List.of(),
                    List.of(),
                    false);
        }

        EvidenceToFactMapping mapping = applicableMappings.get(0);
        if (isInvalidSubstantiveOutputMapping(mapping)) {
            return blockedInvalidMappingResult(factKey, mapping, context);
        }
        List<EvidenceObservation> orderedObservations = observations.stream()
                .filter(observation -> observation == null
                        || mapping.allowedDimensions().isEmpty()
                        || mapping.allowedDimensions().contains(observation.dimension()))
                .sorted(Comparator.comparing(observation -> observation == null ? "" : observation.id().value()))
                .toList();

        List<String> allReasons = new ArrayList<>();
        List<String> allSourceReferences = new ArrayList<>();
        List<String> allEvidenceReferences = new ArrayList<>();
        List<String> allConflictReferences = new ArrayList<>();
        List<ConvertedObservation> convertedObservations = new ArrayList<>();
        NormalizationStatus firstUnresolvedStatus = null;
        boolean unresolvedInput = false;

        for (EvidenceObservation observation : orderedObservations) {
            if (observation == null) {
                allReasons.add("INVALID_EVIDENCE");
                unresolvedInput = true;
                firstUnresolvedStatus = firstUnresolvedStatus == null ? NormalizationStatus.INVALID_EVIDENCE : firstUnresolvedStatus;
                continue;
            }
            collectReferences(observation, allSourceReferences, allEvidenceReferences);

            NormalizationStatus requirementStatus = requirementStatus(observation, mapping, context);
            if (requirementStatus != null) {
                allReasons.add(requirementStatus.name());
                unresolvedInput = true;
                firstUnresolvedStatus = firstUnresolvedStatus == null ? requirementStatus : firstUnresolvedStatus;
                continue;
            }

            EvidenceToFactMapping.ConvertedFact converted;
            try {
                converted = mapping.conversion().convert(observation, mapping, context);
            } catch (RuntimeException failure) {
                allReasons.add("CONVERSION_FAILURE");
                unresolvedInput = true;
                firstUnresolvedStatus = firstUnresolvedStatus == null ? NormalizationStatus.BLOCKED : firstUnresolvedStatus;
                continue;
            }
            if (converted == null) {
                allReasons.add("CONVERSION_FAILURE");
                unresolvedInput = true;
                firstUnresolvedStatus = firstUnresolvedStatus == null ? NormalizationStatus.BLOCKED : firstUnresolvedStatus;
                continue;
            }

            ConvertedObservation convertedObservation = new ConvertedObservation(observation, converted);
            convertedObservations.add(convertedObservation);
            allReasons.addAll(convertedObservation.reasons());
            if (converted.state() == KnowledgeState.CONFLICTING) {
                allConflictReferences.add(observation.id().value());
            }
        }

        NormalizationStatus status;
        List<NormalizedFactObservation> normalizedObservations;
        List<Object> values = convertedObservations.stream()
                .filter(item -> item.converted().state() == KnowledgeState.KNOWN)
                .map(item -> item.converted().value().orElse(null))
                .toList();

        if (convertedObservations.isEmpty()) {
            status = firstUnresolvedStatus == null ? NormalizationStatus.SUCCESS : firstUnresolvedStatus;
            normalizedObservations = List.of();
        } else if (convertedObservations.stream().anyMatch(item -> item.converted().state() == KnowledgeState.CONFLICTING)) {
            status = NormalizationStatus.CONFLICTING_EVIDENCE;
            normalizedObservations = buildNormalizedObservations(factKey, mapping, convertedObservations, KnowledgeState.CONFLICTING, Optional.empty(), context.normalizerVersion(), context.jurisdiction(), allReasons);
        } else if (values.size() == convertedObservations.size() && distinctValues(values) == 1) {
            status = NormalizationStatus.SUCCESS;
            normalizedObservations = buildNormalizedObservations(factKey, mapping, convertedObservations, KnowledgeState.KNOWN, Optional.of(values.get(0)), context.normalizerVersion(), context.jurisdiction(), allReasons);
        } else if (convertedObservations.stream().allMatch(item -> item.converted().state() == KnowledgeState.KNOWN)) {
            status = NormalizationStatus.CONFLICTING_EVIDENCE;
            normalizedObservations = buildNormalizedObservations(factKey, mapping, convertedObservations, KnowledgeState.CONFLICTING, Optional.empty(), context.normalizerVersion(), context.jurisdiction(), allReasons);
            allConflictReferences.addAll(convertedObservations.stream().map(item -> item.observation().id().value()).toList());
        } else {
            NormalizationStatus unresolvedStatus = convertedObservations.stream()
                    .map(item -> item.converted().state())
                    .filter(state -> state != KnowledgeState.KNOWN)
                    .map(this::stateToStatus)
                    .findFirst()
                    .orElse(firstUnresolvedStatus == null ? NormalizationStatus.MANUAL_REVIEW_REQUIRED : firstUnresolvedStatus);
            status = unresolvedStatus;
            normalizedObservations = List.of();
        }

        if (unresolvedInput) {
            status = firstUnresolvedStatus != null ? firstUnresolvedStatus : NormalizationStatus.BLOCKED;
            normalizedObservations = List.of();
        }
        boolean safe = status == NormalizationStatus.SUCCESS
                && !normalizedObservations.isEmpty()
                && normalizedObservations.stream().allMatch(item -> {
                    var fact = item.factObservation();
                    return fact.knowledgeState() == KnowledgeState.KNOWN
                            && fact.value().isPresent()
                            && fact.verification().isPresent()
                            && fact.dimension() == FactObservation.ObservationDimension.SUBSTANTIVE;
                });
        List<String> sortedReasons = allReasons.stream().distinct().sorted().toList();
        List<String> sortedSources = allSourceReferences.stream().distinct().sorted().toList();
        List<String> sortedEvidence = allEvidenceReferences.stream().distinct().sorted().toList();
        List<String> sortedConflicts = allConflictReferences.stream().distinct().sorted().toList();

        return new NormalizationResult(
                status,
                factKey,
                normalizedObservations,
                sortedReasons,
                List.of(),
                mapping.mappingVersion(),
                mapping.release().releaseReference(),
                sortedSources,
                sortedEvidence,
                sortedConflicts,
                safe);
    }

    private List<EvidenceToFactMapping> preferMatchingOutput(List<EvidenceToFactMapping> mappings, List<EvidenceObservation> observations) {
        if (mappings.size() <= 1) {
            return mappings;
        }
        Set<FactObservation.ObservationDimension> dimensions = observations.stream()
                .filter(observation -> observation != null)
                .map(observation -> FactObservation.ObservationDimension.valueOf(observation.dimension().name()))
                .collect(java.util.stream.Collectors.toSet());
        List<EvidenceToFactMapping> matching = mappings.stream()
                .filter(mapping -> dimensions.contains(mapping.outputDimension()))
                .toList();
        return matching.isEmpty() ? mappings : matching;
    }

    private boolean acceptsAnyObservation(EvidenceToFactMapping mapping, List<EvidenceObservation> observations) {
        if (observations.isEmpty()) {
            return true;
        }
        if (mapping.allowedDimensions().isEmpty()) {
            return true;
        }
        return observations.stream()
                .anyMatch(observation -> observation != null && mapping.allowedDimensions().contains(observation.dimension()));
    }

    private static boolean isInvalidSubstantiveOutputMapping(EvidenceToFactMapping mapping) {
        if (mapping.outputDimension() != FactObservation.ObservationDimension.SUBSTANTIVE) {
            return false;
        }
        return mapping.allowedDimensions().isEmpty()
                || mapping.allowedDimensions().stream()
                        .anyMatch(dimension -> dimension != EvidenceDimension.SUBSTANTIVE);
    }

    private NormalizationResult blockedInvalidMappingResult(
            FactKey factKey,
            EvidenceToFactMapping mapping,
            NormalizationContext context) {
        return new NormalizationResult(
                NormalizationStatus.BLOCKED,
                factKey,
                List.of(),
                List.of("INVALID_MAPPING_DIMENSION"),
                List.of("Mapping " + mapping.mappingId() + " has a SUBSTANTIVE output with empty or non-substantive allowed dimensions"),
                context.pinnedMappingVersion().orElse(mapping.mappingVersion()),
                context.pinnedReleaseReference().orElse(mapping.release().releaseReference()),
                List.of(),
                List.of(),
                List.of(),
                false);
    }

    private NormalizationStatus requirementStatus(
            EvidenceObservation observation,
            EvidenceToFactMapping mapping,
            NormalizationContext context) {
        if (!mapping.allowedDimensions().isEmpty()
                && !mapping.allowedDimensions().contains(observation.dimension())) {
            return NormalizationStatus.UNSUPPORTED_EVIDENCE;
        }
        if (!mapping.requiredCheckIds().isEmpty()) {
            for (String requiredCheckId : mapping.requiredCheckIds()) {
                var check = observation.checks().stream()
                        .filter(item -> item.checkId().value().equals(requiredCheckId))
                        .findFirst();
                if (check.isEmpty()) {
                    return NormalizationStatus.INSUFFICIENT_PROVENANCE;
                }
                if (check.get().status() != mapping.requiredCheckStatus()) {
                    return NormalizationStatus.INSUFFICIENT_PROVENANCE;
                }
            }
        }
        if (mapping.requiresFreshnessCurrent() && !mapping.requiredCheckIds().isEmpty()) {
            for (String requiredCheckId : mapping.requiredCheckIds()) {
                boolean current = observation.freshnessAssessments().stream()
                        .filter(item -> item.checkId().value().equals(requiredCheckId))
                        .anyMatch(item -> item.status() == FreshnessStatus.CURRENT_FOR_CHECK);
                if (!current) {
                    return NormalizationStatus.INSUFFICIENT_PROVENANCE;
                }
            }
        }
        if (mapping.requiresProvenanceComplete()
                && observation.provenanceAssessment().status() != ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE) {
            return NormalizationStatus.INSUFFICIENT_PROVENANCE;
        }
        if (mapping.requiredContextStatus() != null
                && observation.observationContext().status() != mapping.requiredContextStatus()) {
            return NormalizationStatus.INSUFFICIENT_PROVENANCE;
        }
        if (mapping.requiresJurisdiction()) {
            if (context.jurisdiction().isBlank() || mapping.requiredJurisdiction().filter(v -> !v.equals(context.jurisdiction())).isPresent()) {
                return NormalizationStatus.BLOCKED;
            }
        }
        if (mapping.requiresCompleteValidityBounds()
                && (observation.validFrom().isEmpty() || observation.validTo().isEmpty())) {
            return NormalizationStatus.INSUFFICIENT_PROVENANCE;
        }
        if (mapping.requiresValidityOnAssessmentDate()) {
            if (observation.validFrom().isEmpty() || observation.validTo().isEmpty()) {
                return NormalizationStatus.INSUFFICIENT_PROVENANCE;
            }
            Instant assessmentInstant = context.assessmentDate().atStartOfDay(ZoneOffset.UTC).toInstant();
            if (assessmentInstant.isBefore(observation.validFrom().get())
                    || assessmentInstant.isAfter(observation.validTo().get())) {
                return NormalizationStatus.INSUFFICIENT_PROVENANCE;
            }
        }
        if (observation.availability().status() == EvidenceAvailability.SOURCE_UNAVAILABLE
                || observation.availability().status() == EvidenceAvailability.INACCESSIBLE
                || observation.availability().status() == EvidenceAvailability.INCOMPLETE) {
            return NormalizationStatus.INSUFFICIENT_PROVENANCE;
        }
        return null;
    }

    private Optional<FactContext.Verification> verificationFor(EvidenceObservation observation, EvidenceToFactMapping mapping) {
        return observation.checks().stream()
                .filter(check -> mapping.requiredCheckIds().isEmpty()
                        ? check.status() == EvidenceCheckStatus.VERIFIED_FOR_CHECK
                        : mapping.requiredCheckIds().contains(check.checkId().value())
                                && check.status() == EvidenceCheckStatus.VERIFIED_FOR_CHECK)
                .findFirst()
                .map(check -> new FactContext.Verification(
                        check.checkId().value(),
                        check.subjectReference().value(),
                        check.verifierReference().orElse("unspecified"),
                        check.methodOrProviderReference().map(ref -> ref.version()).orElse("unspecified"),
                        check.observedAt(),
                        check.sourceReferences().stream().map(ref -> ref.subjectId()).toList()));
    }

    private static <T> T requireNonNull(T value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value;
    }

    private List<NormalizedFactObservation> buildNormalizedObservations(
            FactKey factKey,
            EvidenceToFactMapping mapping,
            List<ConvertedObservation> convertedObservations,
            KnowledgeState state,
            Optional<Object> value,
            String normalizerVersion,
            String jurisdiction,
            List<String> reasons) {
        List<NormalizedFactObservation> result = new ArrayList<>();
        for (ConvertedObservation item : convertedObservations) {
            FactObservation factObservation = new FactObservation(
                    factKey,
                    state,
                    value,
                    verificationFor(item.observation(), mapping),
                    item.observation().subject().value(),
                    item.observation().checks().stream().flatMap(check -> check.sourceReferences().stream().map(ref -> ref.subjectId())).distinct().sorted().toList(),
                    item.observation().provenance().sourceLocator().stream().toList(),
                    item.observation().observedAt(),
                    normalizerVersion,
                    item.observation().validFrom().map(Instant::toEpochMilli).map(millis -> java.time.LocalDate.ofInstant(Instant.ofEpochMilli(millis), ZoneOffset.UTC)).or(() -> Optional.empty()),
                    item.observation().validTo().map(Instant::toEpochMilli).map(millis -> java.time.LocalDate.ofInstant(Instant.ofEpochMilli(millis), ZoneOffset.UTC)).or(() -> Optional.empty()),
jurisdiction.isBlank() ? Optional.empty() : Optional.of(jurisdiction),
                    mapping.outputDimension() == com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation.ObservationDimension.SUBSTANTIVE
                            ? com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation.ObservationDimension.SUBSTANTIVE
                            : mapping.outputDimension() == com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation.ObservationDimension.ADMINISTRATIVE
                            ? com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation.ObservationDimension.ADMINISTRATIVE
                            : mapping.outputDimension() == com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation.ObservationDimension.PAYMENT
                            ? com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation.ObservationDimension.PAYMENT
                            : com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation.ObservationDimension.TECHNICAL);
            NormalizedFactObservation normalized = new NormalizedFactObservation(
                    factObservation,
                    item.observation().id().value(),
                    mapping.mappingId(),
                    mapping.mappingVersion(),
                    item.observation().checks().stream().map(check -> check.checkId().value()).sorted().toList(),
                    List.of(item.observation().id().value()),
                    item.converted().state() == KnowledgeState.CONFLICTING ? List.of(item.observation().id().value()) : List.of(),
                    reasons);
            result.add(normalized);
        }
        return result;
    }

    private int distinctValues(List<Object> values) {
        return (int) values.stream().distinct().count();
    }

    private NormalizationStatus stateToStatus(KnowledgeState state) {
        return switch (state) {
            case CONFLICTING -> NormalizationStatus.CONFLICTING_EVIDENCE;
            case STALE -> NormalizationStatus.INSUFFICIENT_PROVENANCE;
            case INCOMPLETE -> NormalizationStatus.INSUFFICIENT_PROVENANCE;
            case UNAVAILABLE -> NormalizationStatus.INSUFFICIENT_PROVENANCE;
            case NOT_PROVIDED -> NormalizationStatus.INSUFFICIENT_PROVENANCE;
            case NOT_APPLICABLE -> NormalizationStatus.MANUAL_REVIEW_REQUIRED;
            case KNOWN -> NormalizationStatus.SUCCESS;
        };
    }

    private void collectReferences(
            EvidenceObservation observation,
            List<String> sourceReferences,
            List<String> evidenceReferences) {
        evidenceReferences.add(observation.id().value());
        observation.checks().forEach(check ->
                check.sourceReferences().forEach(ref -> sourceReferences.add(ref.subjectId())));
        observation.provenance().sourceLocator().ifPresent(sourceReferences::add);
    }

    private record ConvertedObservation(EvidenceObservation observation, EvidenceToFactMapping.ConvertedFact converted) {
        public List<String> reasons() {
            return List.of();
        }
    }

    public record NormalizationRequest(
            List<EvidenceObservation> observations,
            Set<FactKey> requestedFactKeys,
            NormalizationContext context,
            List<EvidenceToFactMapping> mappings) {
        public NormalizationRequest {
            Objects.requireNonNull(observations, "observations");
            Objects.requireNonNull(requestedFactKeys, "requestedFactKeys");
            Objects.requireNonNull(context, "context");
            Objects.requireNonNull(mappings, "mappings");
        }
    }
}