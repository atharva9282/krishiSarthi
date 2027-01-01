package com.krishisaarthi.backend.knowledge.storage;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PgVectorStoreRepositoryTest {

    @Test
    void roundTripsVectorLiteralAccurately() {
        float[] original = new float[]{0.125f, -0.5f, 0.0f, 1.0f};
        String literal = PgVectorStoreRepository.toVectorLiteral(original);
        assertEquals("[0.125,-0.5,0.0,1.0]", literal);
        assertArrayEquals(original, PgVectorStoreRepository.parseVectorLiteral(literal));
    }

    @Test
    void rejectsNonFiniteVectorValues() {
        assertThrows(IllegalArgumentException.class,
                () -> PgVectorStoreRepository.toVectorLiteral(new float[]{0.1f, Float.NaN}));
        assertThrows(IllegalArgumentException.class,
                () -> PgVectorStoreRepository.toVectorLiteral(new float[]{Float.POSITIVE_INFINITY}));
    }

    @Test
    void rejectsInvalidDimensionInConstructor() {
        assertThrows(IllegalArgumentException.class,
                () -> new PgVectorStoreRepository(null, 0));
    }
}
