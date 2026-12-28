package com.krishisaarthi.backend.schemes.pmkisan.normalization;

/** Status of a historical replay attempt. No silent fallback is permitted. */
public enum ReplayStatus {
    /** Reproduced identically to the original result. */
    COMPLETE,
    /** Reproduced but with partial gaps that do not alter the logical outcome. */
    INCOMPLETE,
    /** Cannot reproduce because required historical artifacts are missing. */
    NOT_REPRODUCIBLE,
    /** Original snapshot or input is structurally invalid. */
    INVALID
}