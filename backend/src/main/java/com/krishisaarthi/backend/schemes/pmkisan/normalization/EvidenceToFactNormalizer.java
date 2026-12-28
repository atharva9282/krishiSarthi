package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.domain.KnowledgeState;
import com.krishisaarthi.backend.schemes.pmkisan.evaluation.FactObservation;
import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceAvailability;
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

public final class EvidenceToFactNormalizer {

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
                    List.of(),
                    List.of(),
                    List.of(),
                    false);
        }

        Set<String> usableMappingIds = new TreeSet<>();
        for (EvidenceToFactMapping mapping : usableMappings) {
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
                    List.of(),
                    List.of(),
                    List.of(),
                    false);
        }

        EvidenceToFactMapping mapping = usableMappings.get(0);
        List<EvidenceObservation> orderedObservations = observations.stream()
                .sorted(Comparator.comparing(observation -> observation == null ? "" : observation.id().value()))
                .toList();

        List<String> allReasons = new ArrayList<>();
        List<String> allSourceReferences = new ArrayList<>();
        List<String> allEvidenceReferences = new ArrayList<>();
        List<String> allConflictReferences = new ArrayList<>();
        List<ConvertedObservation> convertedObservations = new ArrayList<>();
        NormalizationStatus firstUnresolvedStatus = null;

        for (EvidenceObservation observation : orderedObservations) {
            if (observation == null) {
                allReasons.add("INVALID_EVIDENCE");
                firstUnresolvedStatus = firstUnresolvedStatus == null ? NormalizationStatus.INVALID_EVIDENCE : firstUnresolvedStatus;
                continue;
            }
            collectReferences(observation, allSourceReferences, allEvidenceReferences);

            NormalizationStatus requirementStatus = requirementStatus(observation, mapping, context);
            if (requirementStatus != null) {
                allReasons.add(requirementStatus.name());
                firstUnresolvedStatus = firstUnresolvedStatus == null ? requirementStatus : firstUnresolvedStatus;
                continue;
            }

            EvidenceToFactMapping.ConvertedFact converted;
            try {
                converted = mapping.conversion().convert(observation, mapping, context);
            } catch (RuntimeException failure) {
                allReasons.add("CONVERSION_FAILURE");
                firstUnresolvedStatus = firstUnresolvedStatus == null ? NormalizationStatus.BLOCKED : firstUnresolvedStatus;
                continue;
            }
            if (converted == null) {
                allReasons.add("CONVERSION_FAILURE");
                firstUnresolvedStatus = firstUnresolvedStatus == null ? NormalizationStatus.BLOCKED : firstUnresolvedStatus;
                continue;
            }

            ConvertedObservation convertedObservation = new ConvertedObservation(observation, converted);
            convertedObservations.add(convertedObservation);
            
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
            normalizedObservations = buildNormalizedObservations(factKey, mapping, convertedObservations, KnowledgeState.CONFLICTING, Optional.empty(), allReasons);
        } else if (values.size() == convertedObservations.size() && distinctValues(values) == 1) {
            status = NormalizationStatus.SUCCESS;
            normalizedObservations = buildNormalizedObservations(factKey, mapping, convertedObservations, KnowledgeState.KNOWN, Optional.of(values.get(0)), allReasons);
        } else if (convertedObservations.stream().allMatch(item -> item.converted().state() == KnowledgeState.KNOWN)) {
            status = NormalizationStatus.CONFLICTING_EVIDENCE;
            normalizedObservations = buildNormalizedObservations(factKey, mapping, convertedObservations, KnowledgeState.CONFLICTING, Optional.empty(), allReasons);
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

        boolean safe = status == NormalizationStatus.SUCCESS && !normalizedObservations.isEmpty();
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
                sortedSources,
                sortedEvidence,
                sortedConflicts,
                safe);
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
                return NormalizationStatus.INSUFFICIENT_PROVENANCE;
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

    private List<NormalizedFactObservation> buildNormalizedObservations(
            FactKey factKey,
            EvidenceToFactMapping mapping,
            List<ConvertedObservation> convertedObservations,
            KnowledgeState state,
            Optional<Object> value,
            List<String> reasons) {
        List<NormalizedFactObservation> result = new ArrayList<>();
        for (ConvertedObservation item : convertedObservations) {
            FactObservation factObservation = new FactObservation(
                    factKey,
                    state,
                    value,
                    item.observation().checks().stream()
                            .filter(check -> mapping.requiredCheckIds().contains(check.checkId().value()))
                            .findFirst()
                            .map(check -> new com.krishisaarthi.backend.schemes.pmkisan.domain.FactContext.Verification(
                                    check.checkId().value(),
                                    check.subjectReference().value(),
                                    check.verifierReference().orElse("unspecified"),
                                    check.methodOrProviderReference().map(ref -> ref.version()).orElse("unspecified"),
                                    check.observedAt(),
                                    check.sourceReferences().stream().map(ref -> ref.subjectId()).toList()))
                            .or(() -> item.observation().checks().stream().findFirst().map(check ->
                                    new com.krishisaarthi.backend.schemes.pmkisan.domain.FactContext.Verification(
                                            check.checkId().value(),
                                            check.subjectReference().value(),
                                            check.verifierReference().orElse("unspecified"),
                                            check.methodOrProviderReference().map(ref -> ref.version()).orElse("unspecified"),
                                            check.observedAt(),
                                            check.sourceReferences().stream().map(ref -> ref.subjectId()).toList()))),
                    item.observation().subject().value(),
                    item.observation().checks().stream().flatMap(check -> check.sourceReferences().stream().map(ref -> ref.subjectId())).distinct().sorted().toList(),
                    item.observation().provenance().sourceLocator().stream().toList(),
                    item.observation().observedAt(),
                    mapping.mappingVersion(),
                    item.observation().validFrom().map(Instant::toEpochMilli).map(millis -> java.time.LocalDate.ofInstant(Instant.ofEpochMilli(millis), ZoneOffset.UTC)).or(() -> Optional.empty()),
                    item.observation().validTo().map(Instant::toEpochMilli).map(millis -> java.time.LocalDate.ofInstant(Instant.ofEpochMilli(millis), ZoneOffset.UTC)).or(() -> Optional.empty()),
                    Optional.empty(),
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
