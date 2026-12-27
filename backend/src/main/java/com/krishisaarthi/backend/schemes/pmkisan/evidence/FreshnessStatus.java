package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Freshness is specific to an assessment policy and is not a validity or eligibility result. */
public enum FreshnessStatus {
    NOT_ASSESSED,
    CURRENT_FOR_CHECK,
    STALE,
    UNKNOWN,
    REQUIRES_REVIEW
}
