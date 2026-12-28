package com.krishisaarthi.backend.schemes.pmkisan.normalization;

/** Normalization outcome. This is not an eligibility outcome or KnowledgeState. */
public enum NormalizationStatus {
    SUCCESS,
    PARTIAL_NORMALIZATION,
    UNSUPPORTED_EVIDENCE,
    INVALID_EVIDENCE,
    MISSING_MAPPING,
    AMBIGUOUS_MAPPING,
    INSUFFICIENT_PROVENANCE,
    CONFLICTING_EVIDENCE,
    MANUAL_REVIEW_REQUIRED,
    BLOCKED
}