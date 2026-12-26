package com.krishisaarthi.backend.schemes.pmkisan.domain;

/** Knowledge of one fact, independent of eligibility or verification outcomes. */
public enum KnowledgeState {
    KNOWN, NOT_PROVIDED, UNAVAILABLE, INCOMPLETE, CONFLICTING, STALE, NOT_APPLICABLE
}
