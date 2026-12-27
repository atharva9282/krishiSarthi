package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Supplied provenance values; optional values are never synthesized by the model. */
public record EvidenceProvenance(
        Optional<VersionReference> sourceIdentity,
        Optional<Instant> acquiredAt,
        Optional<Instant> observedAt,
        Optional<String> recordingActorOrProcess,
        Optional<VersionReference> methodOrProvider,
        Optional<String> sourceLocator,
        Optional<VersionReference> verificationReference,
        Optional<VersionReference> versionInformation) {

    public EvidenceProvenance {
        sourceIdentity = require(sourceIdentity, "sourceIdentity");
        Objects.requireNonNull(acquiredAt, "acquiredAt");
        Objects.requireNonNull(observedAt, "observedAt");
        recordingActorOrProcess = clean(recordingActorOrProcess, "recordingActorOrProcess");
        Objects.requireNonNull(methodOrProvider, "methodOrProvider");
        sourceLocator = clean(sourceLocator, "sourceLocator");
        Objects.requireNonNull(verificationReference, "verificationReference");
        Objects.requireNonNull(versionInformation, "versionInformation");
    }

    private static <T> Optional<T> require(Optional<T> value, String name) {
        return Objects.requireNonNull(value, name);
    }

    private static Optional<String> clean(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        if (value.filter(String::isBlank).isPresent()) throw new IllegalArgumentException("Blank " + name);
        return value;
    }
}
