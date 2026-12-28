package com.krishisaarthi.backend.schemes.pmkisan.aggregation;

/** Process status; deliberately separate from the five substantive eligibility outcomes. */
public enum AggregationStatus {
    FINAL,
    CONFIGURATION_ERROR,
    INVALID_INPUT,
    NOT_ASSESSABLE
}
