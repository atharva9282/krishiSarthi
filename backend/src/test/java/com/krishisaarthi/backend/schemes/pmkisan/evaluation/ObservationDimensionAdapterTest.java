package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceDimension;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ObservationDimensionAdapterTest {
    @Test
    void mapsEveryDimensionLosslesslyInBothDirections() {
        for (FactObservation.ObservationDimension dimension : FactObservation.ObservationDimension.values()) {
            EvidenceDimension evidence = ObservationDimensionAdapter.toEvidence(dimension);
            assertEquals(dimension.name(), evidence.name());
            assertEquals(dimension, ObservationDimensionAdapter.toFactObservation(evidence));
        }
    }

    @Test
    void rejectsNullRatherThanInventingADimension() {
        assertThrows(NullPointerException.class, () -> ObservationDimensionAdapter.toEvidence(null));
        assertThrows(NullPointerException.class, () -> ObservationDimensionAdapter.toFactObservation(null));
    }
}
