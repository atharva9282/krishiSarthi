package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Immutable chain of corrections. Each correction references its predecessor; originals are never mutated. */
public final class CorrectionChain {
    private final List<CorrectionRecord> records;

    private CorrectionChain(List<CorrectionRecord> records) {
        this.records = Collections.unmodifiableList(new ArrayList<>(records));
    }

    public static CorrectionChain empty() {
        return new CorrectionChain(List.of());
    }

    public CorrectionChain add(CorrectionRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("record is required");
        }
        List<CorrectionRecord> next = new ArrayList<>(records);
        next.add(record);
        return new CorrectionChain(next);
    }

    public List<CorrectionRecord> records() {
        return records;
    }

    public Optional<CorrectionRecord> latest() {
        if (records.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(records.get(records.size() - 1));
    }

    public int size() {
        return records.size();
    }
}