package com.krishisaarthi.backend.schemes.pmkisan.normalization;

/** Lifecycle state of an evidence-to-fact mapping definition. Approval is separate from activation. */
public enum MappingLifecycle {
    DRAFT,
    REVIEWED,
    APPROVED,
    ACTIVE,
    SUPERSEDED,
    REVOKED,
    INACTIVE,
    RETIRED
}