package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.rules.RuleId;
import java.util.Map;
import java.util.Optional;

/** Explicit release injection; it never derives approvals from the research catalogue. */
public final class RuleReleaseRegistry {
    private final Map<RuleId, RuleRelease> releases;
    public RuleReleaseRegistry(Map<RuleId, RuleRelease> releases) { this.releases = Map.copyOf(releases); }
    public Optional<RuleRelease> find(RuleId id) { return Optional.ofNullable(releases.get(id)); }
}
