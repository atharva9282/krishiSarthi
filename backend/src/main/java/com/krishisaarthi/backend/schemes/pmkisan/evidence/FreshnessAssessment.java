package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Records freshness only against an explicitly named policy/version and assessment. */
public record FreshnessAssessment(
        EvidenceCheckId checkId,
        FreshnessStatus status,
        Optional<String> assessmentReference,
        Optional<VersionReference> policyVersion,
        Optional<Instant> assessedAt,
        Optional<String> reason) {

    public FreshnessAssessment {
        Objects.requireNonNull(checkId, "checkId");
        Objects.requireNonNull(status, "status");
        assessmentReference = clean(assessmentReference, "assessmentReference");
        Objects.requireNonNull(policyVersion, "policyVersion");
        Objects.requireNonNull(assessedAt, "assessedAt");
        reason = cleanText(reason, "reason");
        policyVersion.ifPresent(ref -> EvidenceIdentifierValidation.requireReference(ref, "policyVersion"));
        boolean hasContext = assessmentReference.isPresent() || policyVersion.isPresent() || assessedAt.isPresent();
        if (status == FreshnessStatus.CURRENT_FOR_CHECK || status == FreshnessStatus.STALE) {
            if (assessmentReference.isEmpty() || policyVersion.isEmpty() || assessedAt.isEmpty()) {
                throw new IllegalArgumentException("A freshness conclusion requires assessment, policy version, and time");
            }
        } else if (status == FreshnessStatus.NOT_ASSESSED && hasContext) {
            throw new IllegalArgumentException("NOT_ASSESSED cannot carry a completed assessment context");
        }
        if (status == FreshnessStatus.REQUIRES_REVIEW && reason.isEmpty()) {
            throw new IllegalArgumentException("REQUIRES_REVIEW requires a reason");
        }
    }

    private static Optional<String> clean(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        value.ifPresent(v -> EvidenceIdentifierValidation.requireToken(v, name));
        return value;
    }

    private static Optional<String> cleanText(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        if (value.filter(String::isBlank).isPresent()) throw new IllegalArgumentException("Blank " + name);
        return value;
    }
}
