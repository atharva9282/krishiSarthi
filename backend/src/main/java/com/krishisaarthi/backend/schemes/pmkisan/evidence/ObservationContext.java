package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import java.util.Objects;
import java.util.Optional;

/** Explicit observation-time context state; the referenced context's meaning is owned externally. */
public record ObservationContext(
        ObservationContextStatus status,
        Optional<VersionReference> contextReference,
        Optional<String> reason) {

    public ObservationContext {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(contextReference, "contextReference");
        Objects.requireNonNull(reason, "reason");
        contextReference.ifPresent(ref -> EvidenceIdentifierValidation.requireReference(ref, "contextReference"));
        if ((status == ObservationContextStatus.SUPPLIED) != contextReference.isPresent()) {
            throw new IllegalArgumentException("Only SUPPLIED context carries a context reference");
        }
        if (status == ObservationContextStatus.NOT_APPLICABLE
                && reason.filter(String::isBlank).isEmpty()) {
            throw new IllegalArgumentException("NOT_APPLICABLE context requires a reason");
        }
        if (reason.filter(String::isBlank).isPresent()) throw new IllegalArgumentException("Blank context reason");
    }

    public static ObservationContext supplied(VersionReference reference) {
        return new ObservationContext(ObservationContextStatus.SUPPLIED, Optional.of(reference), Optional.empty());
    }

    public static ObservationContext notSupplied() {
        return new ObservationContext(ObservationContextStatus.NOT_SUPPLIED, Optional.empty(), Optional.empty());
    }

    public static ObservationContext unknown() {
        return new ObservationContext(ObservationContextStatus.UNKNOWN, Optional.empty(), Optional.empty());
    }

    public static ObservationContext notApplicable(String reason) {
        return new ObservationContext(ObservationContextStatus.NOT_APPLICABLE, Optional.empty(), Optional.of(reason));
    }
}
