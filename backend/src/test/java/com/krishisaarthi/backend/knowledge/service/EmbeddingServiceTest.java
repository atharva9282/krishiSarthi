package com.krishisaarthi.backend.knowledge.service;

import com.krishisaarthi.backend.knowledge.dto.DocumentChunk;
import com.krishisaarthi.backend.knowledge.dto.EmbeddedChunk;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.embedding.EmbeddingModel;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmbeddingServiceTest {

    @Mock
    private EmbeddingModel embeddingModel;

    private EmbeddingService embeddingService;

    @BeforeEach
    void setUp() {
        embeddingService = new EmbeddingService(embeddingModel);
    }

    @Test
    void generatesEmbeddingSuccessfully() {
        DocumentChunk chunk = new DocumentChunk(0, 1, "PMFBY Kharif premium rate is 2 percent.");
        float[] expectedVector = {0.1f, 0.25f, -0.4f, 0.8f};
        when(embeddingModel.embed(chunk.content())).thenReturn(expectedVector);

        EmbeddedChunk result = embeddingService.embed(chunk);

        assertArrayEquals(expectedVector, result.embedding());
        verify(embeddingModel).embed(chunk.content());
    }

    @Test
    void preservesOriginalChunkMetadata() {
        DocumentChunk chunk = new DocumentChunk(4, 12, "ICAR Kharif rice advisory.");
        when(embeddingModel.embed(chunk.content())).thenReturn(new float[]{0.3f, 0.6f});

        EmbeddedChunk result = embeddingService.embed(chunk);

        assertEquals(chunk, result.chunk());
        assertEquals(4, result.chunk().chunkIndex());
        assertEquals(12, result.chunk().pageNumber());
        assertEquals("ICAR Kharif rice advisory.", result.chunk().content());
    }

    @Test
    void returnsCorrectEmbeddingDimension() {
        DocumentChunk chunk = new DocumentChunk(1, 3, "IMD heavy rainfall warning.");
        when(embeddingModel.embed(chunk.content())).thenReturn(new float[]{0.1f, 0.2f, 0.3f, 0.4f, 0.5f});

        EmbeddedChunk result = embeddingService.embed(chunk);

        assertEquals(5, result.dimension());
        assertEquals(result.embedding().length, result.dimension());
    }

    @Test
    void rejectsNullChunk() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> embeddingService.embed(null)
        );
        assertTrue(exception.getMessage().contains("must not be null"));
        verifyNoInteractions(embeddingModel);
    }

    @Test
    void rejectsBlankChunkContent() {
        DocumentChunk emptyChunk = new DocumentChunk(0, 1, "");
        DocumentChunk whitespaceChunk = new DocumentChunk(1, 1, "   \n\t  ");
        DocumentChunk nullContentChunk = new DocumentChunk(2, 1, null);

        assertThrows(IllegalArgumentException.class, () -> embeddingService.embed(emptyChunk));
        assertThrows(IllegalArgumentException.class, () -> embeddingService.embed(whitespaceChunk));
        assertThrows(IllegalArgumentException.class, () -> embeddingService.embed(nullContentChunk));
        verifyNoInteractions(embeddingModel);
    }

    @Test
    void propagatesEmbeddingModelFailure() {
        DocumentChunk chunk = new DocumentChunk(0, 2, "PM-KISAN installment status.");
        RuntimeException apiFailure = new RuntimeException("Embedding API unavailable");
        when(embeddingModel.embed(chunk.content())).thenThrow(apiFailure);

        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> embeddingService.embed(chunk)
        );
        assertSame(apiFailure, thrown);
    }

    @Test
    void rejectsNullOrEmptyEmbeddingFromModel() {
        DocumentChunk chunk = new DocumentChunk(0, 2, "Wheat rust management.");

        when(embeddingModel.embed(chunk.content())).thenReturn(null);
        assertThrows(IllegalStateException.class, () -> embeddingService.embed(chunk));

        when(embeddingModel.embed(chunk.content())).thenReturn(new float[0]);
        assertThrows(IllegalStateException.class, () -> embeddingService.embed(chunk));
    }

    @Test
    void embedsBatchOfChunksWithConsistentDimensions() {
        List<DocumentChunk> chunks = List.of(
                new DocumentChunk(0, 1, "PMFBY Kharif insurance"),
                new DocumentChunk(1, 2, "PM-KISAN installment")
        );
        when(embeddingModel.embed(List.of("PMFBY Kharif insurance", "PM-KISAN installment")))
                .thenReturn(List.of(new float[]{0.1f, 0.2f, 0.3f}, new float[]{0.4f, 0.5f, 0.6f}));

        List<EmbeddedChunk> results = embeddingService.embedAll(chunks);

        assertEquals(2, results.size());
        assertEquals(3, results.get(0).dimension());
        assertEquals(3, results.get(1).dimension());
        assertEquals(chunks.get(1), results.get(1).chunk());
    }

    @Test
    void rejectsInconsistentDimensionsInBatch() {
        List<DocumentChunk> chunks = List.of(
                new DocumentChunk(0, 1, "Chunk A"),
                new DocumentChunk(1, 1, "Chunk B")
        );
        when(embeddingModel.embed(List.of("Chunk A", "Chunk B")))
                .thenReturn(List.of(new float[]{0.1f, 0.2f}, new float[]{0.1f, 0.2f, 0.3f}));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> embeddingService.embedAll(chunks)
        );
        assertTrue(exception.getMessage().contains("Inconsistent embedding dimension"));
    }

    @Test
    void rejectsNonFiniteValuesFromModel() {
        DocumentChunk chunk = new DocumentChunk(0, 1, "IMD forecast");
        when(embeddingModel.embed(chunk.content())).thenReturn(new float[]{0.1f, Float.NaN});

        assertThrows(IllegalStateException.class, () -> embeddingService.embed(chunk));
    }

    @Test
    void embedsQueryAndRejectsBlankQuery() {
        float[] vector = {0.2f, 0.8f};
        when(embeddingModel.embed("What is PMFBY?")).thenReturn(vector);

        assertArrayEquals(vector, embeddingService.embedQuery("What is PMFBY?"));
        assertThrows(IllegalArgumentException.class, () -> embeddingService.embedQuery("   "));
        assertThrows(IllegalArgumentException.class, () -> embeddingService.embedQuery(null));
    }
}
