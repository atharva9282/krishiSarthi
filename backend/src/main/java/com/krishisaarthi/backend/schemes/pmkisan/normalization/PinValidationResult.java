package com.krishisaarthi.backend.schemes.pmkisan.normalization;

/** Result of validating an assessment pin against a mapping and release. */
public enum PinValidationResult {
    VALID,
    MISSING_PIN,
    MISSING_RELEASE,
    VERSION_MISMATCH,
    MAPPING_NOT_USABLE,
    MAPPING_UNAVAILABLE
}