package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** A scoped observation of item/source availability; pending acquisition is separate from pending checks. */
public record EvidenceAvailabilityAssessment(
        EvidenceAvailability status,
        Optional<VersionReference> itemReference,
        Optional<VersionReference> sourceRouteReference,
        Instant observedAt,
        Optional<String> reason) {

    public EvidenceAvailabilityAssessment {
        Objects.requireNonNull(status, "status");
        itemReference = nonNull(itemReference, "itemReference");
        sourceRouteReference = nonNull(sourceRouteReference, "sourceRouteReference");
        itemReference.ifPresent(ref -> EvidenceIdentifierValidation.requireReference(ref, "itemReference"));
        sourceRouteReference.ifPresent(ref -> EvidenceIdentifierValidation.requireReference(ref, "sourceRouteReference"));
        Objects.requireNonNull(observedAt, "observedAt");
        reason = clean(reason, "reason");
        if (requiresItem(status) && itemReference.isEmpty()) {
            throw new IllegalArgumentException(status + " availability requires an item reference");
        }
        if (status == EvidenceAvailability.NOT_PROVIDED && itemReference.isPresent()) {
            throw new IllegalArgumentException("NOT_PROVIDED cannot reference a received item");
        }
        if (status == EvidenceAvailability.SOURCE_UNAVAILABLE && sourceRouteReference.isEmpty()) {
            throw new IllegalArgumentException("SOURCE_UNAVAILABLE requires a source route reference");
        }
    }

    private static boolean requiresItem(EvidenceAvailability status) {
        return status == EvidenceAvailability.RECEIVED || status == EvidenceAvailability.INACCESSIBLE
                || status == EvidenceAvailability.WITHDRAWN || status == EvidenceAvailability.INCOMPLETE;
    }

    private static <T> Optional<T> nonNull(Optional<T> value, String name) {
        return Objects.requireNonNull(value, name);
    }

    private static Optional<String> clean(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        if (value.filter(String::isBlank).isPresent()) throw new IllegalArgumentException("Blank " + name);
        return value;
    }
}
