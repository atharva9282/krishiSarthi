package com.krishisaarthi.backend.schemes.pmkisan.rules;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DateWindow;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RuleGovernanceTest {
    @Test
    void catalogueRemainsDraftAndPreservesIndividualCitations() {
        var catalogue = RuleCatalogue.load();
        for (var rule : catalogue.all()) {
            assertEquals(RuleGovernance.Lifecycle.DRAFT, rule.governance().lifecycle());
            assertFalse(rule.governance().executable());
            assertTrue(rule.governance().release().isEmpty());
            assertTrue(rule.effectiveFrom().isEmpty());
            assertEquals(rule.sources(), rule.sourceReferences().stream().map(RuleSourceReference::document).toList());
        }
        var multi = catalogue.find(new RuleId("PMK-MASTER-076")).orElseThrow();
        assertEquals(List.of("D-S2", "D-S3"), multi.sourceReferences().stream().map(r -> r.document().key()).toList());
        assertTrue(multi.sourceReferences().getFirst().locator().orElseThrow().contains("PDF pp. 6–9"));
        assertTrue(multi.sourceReferences().getLast().locator().orElseThrow().contains("4.3–4.6"));
    }

    @Test
    void activeAndExecutableMetadataRequireExplicitGovernanceEvidence() {
        var draft = RuleGovernance.draft();
        assertThrows(IllegalArgumentException.class, () -> new RuleGovernance(RuleGovernance.Lifecycle.DRAFT,
                true, Optional.empty(), draft.applicability(), draft.dependencies(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new RuleGovernance(RuleGovernance.Lifecycle.ACTIVE,
                false, Optional.empty(), draft.applicability(), draft.dependencies(), List.of()));
        var release = new RuleGovernance.ApprovedRelease("test-release", "test-approval", Instant.EPOCH);
        assertThrows(IllegalArgumentException.class, () -> new RuleGovernance(RuleGovernance.Lifecycle.ACTIVE,
                true, Optional.of(release), draft.applicability(), draft.dependencies(), List.of()));
        var period = new DateWindow(Optional.of(LocalDate.of(2020, 1, 1)), Optional.of(LocalDate.of(2020, 12, 31)));
        var scope = new RuleGovernance.Applicability(true, Set.of("test scope"), period, List.of("test evidence"));
        var dependencies = new RuleGovernance.Dependencies(true, Set.of(), Set.of());
        assertThrows(IllegalArgumentException.class, () -> new RuleGovernance(RuleGovernance.Lifecycle.ACTIVE,
                true, Optional.of(release), scope, dependencies, List.of("unresolved")));
        // Synthetic metadata exercises invariants only. No catalogue rule is activated.
        var activeMetadata = new RuleGovernance(RuleGovernance.Lifecycle.ACTIVE, true,
                Optional.of(release), scope, dependencies, List.of());
        assertTrue(activeMetadata.executable());
        assertFalse(new RuleGovernance.Applicability(true, Set.of("test scope"),
                DateWindow.unknown(), List.of("test evidence")).established());
    }
}
