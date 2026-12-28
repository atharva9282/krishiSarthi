package com.krishisaarthi.backend.schemes.pmkisan.evaluation;

import com.krishisaarthi.backend.schemes.pmkisan.evidence.EvidenceDimension;
import java.util.Objects;

/** Explicit lossless bridge between the evidence and legacy fact-observation dimension vocabularies. */
public final class ObservationDimensionAdapter {
    private ObservationDimensionAdapter() { }

    public static EvidenceDimension toEvidence(FactObservation.ObservationDimension dimension) {
        return switch (Objects.requireNonNull(dimension, "dimension")) {
            case SUBSTANTIVE -> EvidenceDimension.SUBSTANTIVE;
            case ADMINISTRATIVE -> EvidenceDimension.ADMINISTRATIVE;
            case PAYMENT -> EvidenceDimension.PAYMENT;
            case TECHNICAL -> EvidenceDimension.TECHNICAL;
        };
    }

    public static FactObservation.ObservationDimension toFactObservation(EvidenceDimension dimension) {
        return switch (Objects.requireNonNull(dimension, "dimension")) {
            case SUBSTANTIVE -> FactObservation.ObservationDimension.SUBSTANTIVE;
            case ADMINISTRATIVE -> FactObservation.ObservationDimension.ADMINISTRATIVE;
            case PAYMENT -> FactObservation.ObservationDimension.PAYMENT;
            case TECHNICAL -> FactObservation.ObservationDimension.TECHNICAL;
        };
    }
}
