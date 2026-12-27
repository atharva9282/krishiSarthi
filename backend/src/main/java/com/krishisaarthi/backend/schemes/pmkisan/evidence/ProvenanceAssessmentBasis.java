package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** States whether completeness is externally asserted or recomputed from a supplied route manifest. */
public enum ProvenanceAssessmentBasis {
    NOT_ASSESSED,
    EXTERNAL_ASSERTION,
    LOCAL_ROUTE_VALIDATION,
    UNKNOWN,
    NOT_APPLICABLE
}
