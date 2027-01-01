package com.krishisaarthi.backend.knowledge.model;

import java.util.Arrays;

/**
 * Official agricultural and government knowledge sources supported by KrishiSaarthi.
 */
public enum KnowledgeSource {
    ICAR("ICAR"),
    IMD("IMD"),
    PM_KISAN("PM-KISAN"),
    PMFBY("PMFBY"),
    MOAFW("MoA&FW");

    private final String displayName;

    KnowledgeSource(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    /**
     * Parses a verified source name (supports both hyphenated and underscore forms, case-insensitive).
     *
     * @param value source identifier
     * @return matched {@link KnowledgeSource}
     */
    public static KnowledgeSource fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Source name must not be null or blank");
        }
        String normalized = value.strip().replace('_', '-').replaceAll("\\s+", "-");
        return Arrays.stream(values())
                .filter(source -> source.displayName.equalsIgnoreCase(normalized)
                        || source.name().equalsIgnoreCase(value.strip()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unsupported or unverified knowledge source '" + value.strip()
                                + "'. Supported sources: ICAR, IMD, PM-KISAN, PMFBY, MoA&FW"
                ));
    }
}
