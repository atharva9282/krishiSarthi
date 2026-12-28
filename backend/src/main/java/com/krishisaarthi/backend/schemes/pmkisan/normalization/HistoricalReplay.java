package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import com.krishisaarthi.backend.schemes.pmkisan.normalization.EvidenceToFactNormalizer.NormalizationRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Replays a historical normalization using exactly the pinned artifacts and input references. */
public final class HistoricalReplay {

    public ReplayResult replay(
            String assessmentReference,
            String originalMappingVersion,
            Instant originalObservedAt,
            List<NormalizationResult> originalResults,
            EvidenceToFactNormalizer normalizer,
            NormalizationContext replayContext,
            List<NormalizationRequest> replayRequests,
            boolean historicalArtifactsAvailable) {

        requireNonNull(assessmentReference, "assessmentReference");
        require(originalMappingVersion, "originalMappingVersion");
        requireNonNull(originalObservedAt, "originalObservedAt");
        requireNonNull(originalResults, "originalResults");
        requireNonNull(normalizer, "normalizer");
        requireNonNull(replayContext, "replayContext");
        requireNonNull(replayRequests, "replayRequests");

        List<String> reasons = new ArrayList<>();

        if (!historicalArtifactsAvailable) {
            reasons.add("HISTORICAL_ARTIFACTS_UNAVAILABLE");
            return new ReplayResult(
                    assessmentReference,
                    originalMappingVersion,
                    replayContext.pinnedMappingVersion().orElse("none"),
                    ReplayStatus.NOT_REPRODUCIBLE,
                    reasons,
                    List.of());
        }

        String replayedVersion = replayContext.pinnedMappingVersion().orElse("none");
        if (!replayedVersion.equals(originalMappingVersion)) {
            reasons.add("MAPPING_VERSION_SUBSTITUTION_NOT_PERMITTED");
            return new ReplayResult(
                    assessmentReference,
                    originalMappingVersion,
                    replayedVersion,
                    ReplayStatus.NOT_REPRODUCIBLE,
                    reasons,
                    List.of());
        }

        List<NormalizationResult> replayed = new ArrayList<>();
        boolean complete = true;
        for (NormalizationRequest request : replayRequests) {
            List<NormalizationResult> results = normalizer.normalize(request);
            if (results.isEmpty()) {
                complete = false;
            }
            replayed.addAll(results);
            for (NormalizationResult result : results) {
                if (!result.safeForFactResolution()) {
                    complete = false;
                }
            }
        }

        boolean matchesOriginal = replayed.equals(originalResults);
        ReplayStatus status;
        if (!matchesOriginal) {
            reasons.add("REPLAY_OUTPUT_MISMATCH");
            status = ReplayStatus.NOT_REPRODUCIBLE;
        } else if (!complete) {
            status = ReplayStatus.INCOMPLETE;
        } else {
            status = ReplayStatus.COMPLETE;
        }

        return new ReplayResult(
                assessmentReference,
                originalMappingVersion,
                replayedVersion,
                status,
                List.copyOf(reasons),
                List.copyOf(replayed));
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