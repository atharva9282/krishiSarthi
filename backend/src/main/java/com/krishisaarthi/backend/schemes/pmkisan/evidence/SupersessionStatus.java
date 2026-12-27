package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Relationship state; it does not select a legally or factually superior observation. */
public enum SupersessionStatus {
    RECORDED,
    PENDING_REVIEW,
    DISPUTED,
    UNRESOLVED
}
