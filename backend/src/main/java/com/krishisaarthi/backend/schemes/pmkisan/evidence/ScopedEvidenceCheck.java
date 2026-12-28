package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** An independent check result; success is scoped and never implies a global evidence verification. */
public record ScopedEvidenceCheck(
        EvidenceCheckId checkId,
        EvidenceCheckType type,
        EvidenceCheckStatus status,
        EvidenceSubjectReference subjectReference,
        String scopeReference,
        Instant observedAt,
        Optional<String> verifierReference,
        Optional<VersionReference> methodOrProviderReference,
        Optional<String> reason,
        List<VersionReference> sourceReferences) {

    public ScopedEvidenceCheck {
        Objects.requireNonNull(checkId, "checkId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(subjectReference, "subjectReference");
        EvidenceIdentifierValidation.requireToken(scopeReference, "scopeReference");
        Objects.requireNonNull(observedAt, "observedAt");
        verifierReference = clean(verifierReference, "verifierReference");
        Objects.requireNonNull(methodOrProviderReference, "methodOrProviderReference");
        reason = cleanText(reason, "reason");
        Objects.requireNonNull(sourceReferences, "sourceReferences");
        methodOrProviderReference.ifPresent(ref -> EvidenceIdentifierValidation.requireReference(ref, "methodOrProviderReference"));
        sourceReferences = sourceReferences.stream().map(v -> Objects.requireNonNull(v, "source reference"))
                .peek(v -> EvidenceIdentifierValidation.requireReference(v, "source reference"))
                .distinct().sorted(java.util.Comparator.comparing(VersionReference::subjectId)
                        .thenComparing(VersionReference::version)).toList();
    }

    private static Optional<String> clean(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        value.ifPresent(v -> EvidenceIdentifierValidation.requireToken(v, name));
        return value;
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }

    private static Optional<String> cleanText(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        if (value.filter(String::isBlank).isPresent()) throw new IllegalArgumentException("Blank " + name);
        return value;
    }
}
