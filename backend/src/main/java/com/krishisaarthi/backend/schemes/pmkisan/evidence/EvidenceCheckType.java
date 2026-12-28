package com.krishisaarthi.backend.schemes.pmkisan.evidence;

/** Generic check categories for domain modelling; none performs a check by itself. */
public enum EvidenceCheckType {
    FORMAT_VALIDATION,
    COMPLETENESS_VALIDATION,
    SOURCE_ATTRIBUTION,
    DOCUMENT_CONSISTENCY,
    HUMAN_REVIEW,
    PROVIDER_RESPONSE,
    OTHER
}
