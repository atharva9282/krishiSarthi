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
        recordingActorOrProcess.ifPresent(value -> EvidenceIdentifierValidation.requireToken(value, "recordingActorOrProcess"));
        Objects.requireNonNull(methodOrProvider, "methodOrProvider");
        sourceLocator = clean(sourceLocator, "sourceLocator");
        Objects.requireNonNull(verificationReference, "verificationReference");
        Objects.requireNonNull(versionInformation, "versionInformation");
        sourceIdentity.ifPresent(ref -> EvidenceIdentifierValidation.requireReference(ref, "sourceIdentity"));
        methodOrProvider.ifPresent(ref -> EvidenceIdentifierValidation.requireReference(ref, "methodOrProvider"));
        verificationReference.ifPresent(ref -> EvidenceIdentifierValidation.requireReference(ref, "verificationReference"));
        versionInformation.ifPresent(ref -> EvidenceIdentifierValidation.requireReference(ref, "versionInformation"));
    }

    private static <T> Optional<T> require(Optional<T> value, String name) {
        return Objects.requireNonNull(value, name);
    }

    private static Optional<String> clean(Optional<String> value, String name) {
        Objects.requireNonNull(value, name);
        if (value.filter(String::isBlank).isPresent()) throw new IllegalArgumentException("Blank " + name);
        return value;
    }

    /** Returns the provenance elements actually represented by nonempty supplied fields. */
    public java.util.Set<ProvenanceElement> presentElements() {
        var result = new java.util.HashSet<ProvenanceElement>();
        if (sourceIdentity.isPresent()) result.add(ProvenanceElement.SOURCE_IDENTITY);
        if (acquiredAt.isPresent()) result.add(ProvenanceElement.ACQUISITION_TIME);
        if (observedAt.isPresent()) result.add(ProvenanceElement.OBSERVATION_TIME);
        if (recordingActorOrProcess.isPresent()) result.add(ProvenanceElement.RECORDING_ACTOR_OR_PROCESS);
        if (methodOrProvider.isPresent()) result.add(ProvenanceElement.METHOD_OR_PROVIDER);
        if (sourceLocator.isPresent()) result.add(ProvenanceElement.SOURCE_LOCATOR);
        if (verificationReference.isPresent()) result.add(ProvenanceElement.VERIFICATION_REFERENCE);
        if (versionInformation.isPresent()) result.add(ProvenanceElement.VERSION_INFORMATION);
        return java.util.Set.copyOf(result);
    }
}
