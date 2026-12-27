package com.krishisaarthi.backend.schemes.pmkisan.aggregation;

/** Technical rule finding, not a substantive scheme outcome. */
public enum RuleFindingKind {
    REQUIREMENT_ESTABLISHED,
    DISQUALIFIER_ESTABLISHED,
    NO_DISQUALIFIER_ESTABLISHED,
    OBJECTIVE_CONDITION_OUTSTANDING,
    REQUIRED_FACT_MISSING,
    SOURCE_UNAVAILABLE,
    EVIDENCE_STALE,
    MATERIAL_CONFLICT,
    AUTHORITY_REVIEW_REQUIRED,
    EXCEPTION_ESTABLISHED,
    NOT_APPLICABLE
}
