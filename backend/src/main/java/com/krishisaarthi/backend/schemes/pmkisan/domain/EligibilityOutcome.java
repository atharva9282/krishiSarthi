package com.krishisaarthi.backend.schemes.pmkisan.domain;

/** Substantive assessment vocabulary only. No outcome is calculated in M1. */
public enum EligibilityOutcome {
    ELIGIBLE, INELIGIBLE, CONDITIONAL, MANUAL_REVIEW_REQUIRED, INSUFFICIENT_EVIDENCE
}
