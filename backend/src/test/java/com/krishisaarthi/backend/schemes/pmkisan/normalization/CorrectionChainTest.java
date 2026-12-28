package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CorrectionChainTest {

    @Test
    void emptyChainHasNoRecords() {
        CorrectionChain chain = CorrectionChain.empty();
        assertEquals(0, chain.size());
        assertTrue(chain.latest().isEmpty());
        assertTrue(chain.records().isEmpty());
    }

    @Test
    void addCorrectionCreatesNewChain() {
        CorrectionChain chain = CorrectionChain.empty();
        CorrectionRecord record = correctionRecord("result-1", "result-2");
        CorrectionChain next = chain.add(record);
        assertEquals(1, next.size());
        assertTrue(next.latest().isPresent());
        assertSame(record, next.latest().get());
        assertTrue(chain.records().isEmpty());
    }

    @Test
    void originalChainIsImmutableAfterAdd() {
        CorrectionChain chain = CorrectionChain.empty();
        chain.add(correctionRecord("result-1", "result-2"));
        assertEquals(0, chain.size());
    }

    @Test
    void multipleCorrectionsFormChain() {
        CorrectionChain chain = CorrectionChain.empty();
        chain = chain.add(correctionRecord("result-1", "result-2"));
        chain = chain.add(correctionRecord("result-2", "result-3"));
        assertEquals(2, chain.size());
        assertEquals("result-3", chain.latest().get().correctedResultId());
        assertEquals("result-2", chain.latest().get().predecessorReference());
    }

    @Test
    void correctionRecordRequiresAllFields() {
        assertThrows(IllegalArgumentException.class, () -> new CorrectionRecord(
                null, "result-2", "result-1", Optional.of("reason"), "mv1", "mv2",
                List.of("e1"), List.of("e2"), Instant.parse("2026-01-01T00:00:00Z")));
        assertThrows(IllegalArgumentException.class, () -> new CorrectionRecord(
                "result-1", " ", "result-1", Optional.of("reason"), "mv1", "mv2",
                List.of("e1"), List.of("e2"), Instant.parse("2026-01-01T00:00:00Z")));
    }

    @Test
    void correctionPreservesOriginalAndCorrectedMappingVersions() {
        CorrectionRecord record = correctionRecord("result-1", "result-2");
        assertEquals("mapping-v1", record.originalMappingVersion());
        assertEquals("mapping-v2", record.correctedMappingVersion());
    }

    @Test
    void correctionChainIsUnmodifiable() {
        CorrectionChain chain = CorrectionChain.empty().add(correctionRecord("result-1", "result-2"));
        assertThrows(UnsupportedOperationException.class, () -> chain.records().add(correctionRecord("result-2", "result-3")));
    }

    private CorrectionRecord correctionRecord(String originalResultId, String correctedResultId) {
        return new CorrectionRecord(
                originalResultId, correctedResultId, originalResultId,
                Optional.of("corrected evidence"),
                "mapping-v1", "mapping-v2",
                List.of("evidence-1"), List.of("evidence-2"),
                Instant.parse("2026-01-02T00:00:00Z"));
    }
}
