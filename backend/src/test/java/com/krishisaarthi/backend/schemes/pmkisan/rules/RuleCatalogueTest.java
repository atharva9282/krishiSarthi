package com.krishisaarthi.backend.schemes.pmkisan.rules;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RuleCatalogueTest {
    private final RuleCatalogue catalogue = RuleCatalogue.load();

    @Test
    void cataloguePreservesAllMasterAndOriginalIds() {
        assertEquals(84, catalogue.all().size());
        assertEquals(84, catalogue.all().stream().map(RuleDefinition::originalId).distinct().count());
        for (int i = 1; i <= 84; i++) {
            assertTrue(catalogue.find(new RuleId("PMK-MASTER-%03d".formatted(i))).isPresent());
        }
        assertThrows(IllegalArgumentException.class,
                () -> new RuleCatalogue(List.of(catalogue.all().getFirst(), catalogue.all().getFirst())));
        assertThrows(IllegalArgumentException.class, () -> new RuleId("PMK-MASTER-000"));
        assertThrows(IllegalArgumentException.class, () -> new RuleId("PMK-EXCL-001"));
    }

    @Test
    void everyDefinitionHasInputsAndResolvableSourceMetadata() {
        for (var rule : catalogue.all()) {
            assertFalse(rule.inputConcepts().isEmpty(), rule.id().value());
            assertFalse(rule.sources().isEmpty(), rule.id().value());
            assertFalse(rule.provision().isBlank(), rule.id().value());
            assertFalse(rule.applicability().isBlank(), rule.id().value());
            assertFalse(rule.researchNotes().isBlank(), rule.id().value());
            assertTrue(rule.effectiveFrom().isEmpty(), rule.id().value());
            assertTrue(rule.effectiveTo().isEmpty(), rule.id().value());
            for (var source : rule.sources()) {
                assertTrue(rule.sourceLocator().contains(source.key()), rule.id().value());
                assertFalse(source.description().isBlank());
                assertFalse(source.limitation().isBlank());
            }
        }
    }

    @Test
    void dimensionsRemainSeparate() {
        Map<RuleDimension, Long> counts = catalogue.all().stream()
                .collect(Collectors.groupingBy(RuleDefinition::dimension, Collectors.counting()));
        assertEquals(Map.of(RuleDimension.SUBSTANTIVE, 25L, RuleDimension.ADMINISTRATIVE, 22L,
                RuleDimension.PAYMENT, 23L, RuleDimension.TECHNICAL, 14L), counts);
        assertEquals(RuleDimension.PAYMENT, rule(17).dimension());
        assertEquals(RuleDimension.PAYMENT, rule(26).dimension());
        assertEquals(RuleDimension.ADMINISTRATIVE, rule(44).dimension());
        assertEquals(RuleDimension.SUBSTANTIVE, rule(23).dimension());
    }

    @Test
    void preservesSensitiveBoundariesAndHistoricalLimitations() {
        assertEquals("PMK-EXCL-005", rule(10).originalId());
        assertTrue(rule(10).provision().contains("10,000"));
        assertTrue(rule(13).provision().contains("new uploads"));
        assertTrue(rule(23).sourceLocator().contains("§5.3.4(iii)"));
        assertTrue(rule(23).sourceLocator().contains("PDF p. 4"));
        assertTrue(rule(44).sourceLocator().contains("§5.3.4(iii)"));
        assertNotEquals(rule(23).originalId(), rule(44).originalId());
        assertTrue(rule(24).provision().contains("1 Feb 2019"));
        assertTrue(rule(26).provision().contains("31 Jan 2019"));
        assertTrue(rule(52).applicability().contains("date absent"));
        assertTrue(rule(58).provision().contains("inaccurate bank details"));
    }

    @Test
    void sourceKeysAreConsistentAndDefinitionsAreImmutable() {
        var sources = new HashSet<String>();
        for (var rule : catalogue.all()) {
            for (var source : rule.sources()) sources.add(source.key());
        }
        assertTrue(sources.containsAll(List.of("A-S1", "B-S1", "C-S3", "C-S5", "D-S2", "D-S3")));
        assertThrows(UnsupportedOperationException.class, () -> catalogue.all().clear());
        assertThrows(UnsupportedOperationException.class, () -> rule(1).inputConcepts().clear());
    }

    private RuleDefinition rule(int number) {
        return catalogue.find(new RuleId("PMK-MASTER-%03d".formatted(number))).orElseThrow();
    }
}
