package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Result of one named check for one subject and scope. */
public enum EvidenceCheckStatus {
    NOT_PERFORMED,
    PENDING,
    VERIFIED_FOR_CHECK,
    FAILED_FOR_CHECK,
    UNAVAILABLE
}
