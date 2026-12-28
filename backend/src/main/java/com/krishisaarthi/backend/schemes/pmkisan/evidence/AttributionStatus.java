package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Assessment of attribution/authenticity within a recorded scope; not universal legal acceptance. */
public enum AttributionStatus {
    NOT_ASSESSED,
    PENDING,
    ATTRIBUTION_SUPPORTED,
    AUTHENTICITY_UNRESOLVED,
    REJECTED_WITH_REASON,
    UNABLE_TO_DETERMINE,
    MANUAL_REVIEW_REQUIRED
}
