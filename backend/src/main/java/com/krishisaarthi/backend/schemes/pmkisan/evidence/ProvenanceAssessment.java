package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import com.krishisaarthi.backend.schemes.pmkisan.domain.VersionReference;
import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Provenance completeness assessment, explicitly distinguished as external or locally validated. */
public record ProvenanceAssessment(
        ProvenanceStatus status,
        ProvenanceAssessmentBasis basis,
        Optional<VersionReference> routeRequirementVersion,
        Optional<ProvenanceRequirementManifest> requirementManifest,
        Optional<EvidenceProvenance> provenanceBasis,
        Set<ProvenanceElement> presentElements,
        Set<ProvenanceElement> missingElements,
        Optional<String> assessmentReference,
        Optional<Instant> assessedAt,
        Optional<String> reason) {

    public ProvenanceAssessment {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(basis, "basis");
        Objects.requireNonNull(routeRequirementVersion, "routeRequirementVersion");
        routeRequirementVersion.ifPresent(ref -> EvidenceIdentifierValidation.requireReference(ref, "routeRequirementVersion"));
        Objects.requireNonNull(requirementManifest, "requirementManifest");
        Objects.requireNonNull(provenanceBasis, "provenanceBasis");
        presentElements = Set.copyOf(Objects.requireNonNull(presentElements, "presentElements"));
        missingElements = Set.copyOf(Objects.requireNonNull(missingElements, "missingElements"));
        assessmentReference = cleanReference(assessmentReference, "assessmentReference");
        Objects.requireNonNull(assessedAt, "assessedAt");
        reason = cleanText(reason, "reason");
        if (!java.util.Collections.disjoint(presentElements, missingElements)) {
            throw new IllegalArgumentException("A provenance element cannot be both present and missing");
        }
        validateShape(status, basis, routeRequirementVersion, requirementManifest, provenanceBasis,
                presentElements, missingElements, assessmentReference, assessedAt, reason);
    }

    public static ProvenanceAssessment notAssessed() {
        return new ProvenanceAssessment(ProvenanceStatus.NOT_ASSESSED, ProvenanceAssessmentBasis.NOT_ASSESSED,
                Optional.empty(), Optional.empty(), Optional.empty(), Set.of(), Set.of(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    public static ProvenanceAssessment unknown(Optional<VersionReference> routeVersion, Optional<String> reason) {
        return new ProvenanceAssessment(ProvenanceStatus.UNKNOWN, ProvenanceAssessmentBasis.UNKNOWN,
                routeVersion, Optional.empty(), Optional.empty(), Set.of(), Set.of(), Optional.empty(), Optional.empty(), reason);
    }

    public static ProvenanceAssessment notApplicable(String reason) {
        return new ProvenanceAssessment(ProvenanceStatus.NOT_APPLICABLE, ProvenanceAssessmentBasis.NOT_APPLICABLE,
                Optional.empty(), Optional.empty(), Optional.empty(), Set.of(), Set.of(), Optional.empty(), Optional.empty(), Optional.of(reason));
    }

    /** Records an upstream claim without implying that this process checked route requirements. */
    public static ProvenanceAssessment externalAssertion(ProvenanceStatus claimedStatus, VersionReference routeVersion,
            String assessmentReference, Instant assessedAt, Set<ProvenanceElement> claimedPresent,
            Set<ProvenanceElement> claimedMissing, Optional<String> reason) {
        if (claimedStatus != ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE && claimedStatus != ProvenanceStatus.INCOMPLETE) {
            throw new IllegalArgumentException("External assertion must claim COMPLETE_FOR_SOURCE_ROUTE or INCOMPLETE");
        }
        return new ProvenanceAssessment(claimedStatus, ProvenanceAssessmentBasis.EXTERNAL_ASSERTION,
                Optional.of(routeVersion), Optional.empty(), Optional.empty(), claimedPresent, claimedMissing,
                Optional.of(assessmentReference), Optional.of(assessedAt), reason);
    }

    /** Computes a route result from a supplied versioned manifest and exact provenance value. */
    public static ProvenanceAssessment locallyValidated(ProvenanceRequirementManifest manifest,
            EvidenceProvenance provenance, String assessmentReference, Instant assessedAt) {
        Objects.requireNonNull(manifest, "manifest");
        Objects.requireNonNull(provenance, "provenance");
        Set<ProvenanceElement> present = provenance.presentElements();
        Set<ProvenanceElement> missing = new HashSet<>(manifest.requiredElements());
        missing.removeAll(present);
        ProvenanceStatus result = missing.isEmpty()
                ? ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE : ProvenanceStatus.INCOMPLETE;
        return new ProvenanceAssessment(result, ProvenanceAssessmentBasis.LOCAL_ROUTE_VALIDATION,
                Optional.of(manifest.routeRequirementVersion()), Optional.of(manifest), Optional.of(provenance),
                present, missing, Optional.of(assessmentReference), Optional.of(assessedAt), Optional.empty());
    }

    /** Verifies exact provenance equality and recomputes the route result before observation construction. */
    public boolean supports(EvidenceProvenance provenance) {
        Objects.requireNonNull(provenance, "provenance");
        if (basis != ProvenanceAssessmentBasis.LOCAL_ROUTE_VALIDATION || provenanceBasis.filter(provenance::equals).isEmpty()) {
            return false;
        }
        Set<ProvenanceElement> actualPresent = provenance.presentElements();
        Set<ProvenanceElement> expectedMissing = new HashSet<>(requirementManifest.orElseThrow().requiredElements());
        expectedMissing.removeAll(actualPresent);
        return presentElements.equals(actualPresent) && missingElements.equals(expectedMissing)
                && status == (expectedMissing.isEmpty() ? ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE : ProvenanceStatus.INCOMPLETE);
    }

    private static void validateShape(ProvenanceStatus status, ProvenanceAssessmentBasis basis,
            Optional<VersionReference> routeRequirementVersion,
            Optional<ProvenanceRequirementManifest> requirementManifest,
            Optional<EvidenceProvenance> provenanceBasis, Set<ProvenanceElement> presentElements,
            Set<ProvenanceElement> missingElements, Optional<String> assessmentReference,
            Optional<Instant> assessedAt, Optional<String> reason) {
        if (status == ProvenanceStatus.NOT_ASSESSED) {
            if (basis != ProvenanceAssessmentBasis.NOT_ASSESSED || routeRequirementVersion.isPresent()
                    || requirementManifest.isPresent() || provenanceBasis.isPresent() || !presentElements.isEmpty()
                    || !missingElements.isEmpty() || assessmentReference.isPresent() || assessedAt.isPresent()) {
                throw new IllegalArgumentException("NOT_ASSESSED cannot carry an assessment result");
            }
            return;
        }
        if (status == ProvenanceStatus.NOT_APPLICABLE) {
            if (basis != ProvenanceAssessmentBasis.NOT_APPLICABLE || reason.isEmpty()
                    || routeRequirementVersion.isPresent() || requirementManifest.isPresent() || provenanceBasis.isPresent()
                    || !presentElements.isEmpty() || !missingElements.isEmpty()) {
                throw new IllegalArgumentException("NOT_APPLICABLE requires only an explicit reason");
            }
            return;
        }
        if (status == ProvenanceStatus.UNKNOWN) {
            if (basis != ProvenanceAssessmentBasis.UNKNOWN || requirementManifest.isPresent() || provenanceBasis.isPresent()
                    || !presentElements.isEmpty() || !missingElements.isEmpty()) {
                throw new IllegalArgumentException("UNKNOWN cannot claim a route completeness result");
            }
            return;
        }
        if (status != ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE && status != ProvenanceStatus.INCOMPLETE) {
            throw new IllegalArgumentException("Unsupported provenance status");
        }
        if (routeRequirementVersion.isEmpty() || assessmentReference.isEmpty() || assessedAt.isEmpty()) {
            throw new IllegalArgumentException("A route completeness assertion requires route, reference, and time");
        }
        if (status == ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE && !missingElements.isEmpty()) {
            throw new IllegalArgumentException("Complete provenance cannot claim missing elements");
        }
        if (basis == ProvenanceAssessmentBasis.LOCAL_ROUTE_VALIDATION) {
            ProvenanceRequirementManifest manifest = requirementManifest.orElseThrow(() ->
                    new IllegalArgumentException("Local validation requires a route manifest"));
            provenanceBasis.orElseThrow(() -> new IllegalArgumentException("Local validation requires supporting provenance"));
            if (!manifest.routeRequirementVersion().equals(routeRequirementVersion.orElseThrow())) {
                throw new IllegalArgumentException("Assessment route version must match its manifest");
            }
            if (!manifest.requiredElements().containsAll(missingElements)
                    || !presentElements.equals(provenanceBasis.orElseThrow().presentElements())) {
                throw new IllegalArgumentException("Local assessment elements must match its route and provenance");
            }
            Set<ProvenanceElement> expectedMissing = new HashSet<>(manifest.requiredElements());
            expectedMissing.removeAll(presentElements);
            if (!missingElements.equals(expectedMissing)
                    || status != (expectedMissing.isEmpty() ? ProvenanceStatus.COMPLETE_FOR_SOURCE_ROUTE : ProvenanceStatus.INCOMPLETE)) {
                throw new IllegalArgumentException("Local route result does not match the supplied provenance");
            }
        } else if (basis == ProvenanceAssessmentBasis.EXTERNAL_ASSERTION) {
            if (requirementManifest.isPresent() || provenanceBasis.isPresent()) {
                throw new IllegalArgumentException("External assertion cannot claim local validation inputs");
            }
        } else {
            throw new IllegalArgumentException("Route result requires an external assertion or local validation basis");
        }
    }

    private static Optional<String> cleanReference(Optional<String> value, String name) {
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
