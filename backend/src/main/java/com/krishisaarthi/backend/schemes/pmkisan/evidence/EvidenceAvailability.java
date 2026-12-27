package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Availability of an evidence item or acquisition route, not a fact or eligibility result. */
public enum EvidenceAvailability {
    RECEIVED,
    NOT_PROVIDED,
    SOURCE_UNAVAILABLE,
    INACCESSIBLE,
    PENDING,
    WITHDRAWN,
    INCOMPLETE
}
