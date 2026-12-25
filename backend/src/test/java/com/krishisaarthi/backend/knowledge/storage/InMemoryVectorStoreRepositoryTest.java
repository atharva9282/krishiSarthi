package com.krishisaarthi.backend.knowledge.storage;

import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.dto.VectorSearchQuery;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import com.krishisaarthi.backend.knowledge.model.KnowledgeSource;
import com.krishisaarthi.backend.knowledge.model.Language;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryVectorStoreRepositoryTest {

    @Test
    void returnsEmptyListWhenKnowledgeBaseIsEmpty() {
        InMemoryVectorStoreRepository store = new InMemoryVectorStoreRepository();

        List<RetrievedChunk> results = store.similaritySearch(
                new VectorSearchQuery(new float[]{1f, 0f, 0f}, 5, 0.5)
        );

        assertTrue(results.isEmpty());
        assertEquals(0L, store.countAll());
        assertEquals(Optional.empty(), store.getConfiguredDimension());
    }

    @Test
    void storesRetrievesAndOrdersByCosineSimilarityWithTopKAndThreshold() {
        InMemoryVectorStoreRepository store = new InMemoryVectorStoreRepository();
        DocumentMetadata meta = metadata("doc-1", KnowledgeSource.PMFBY, "Insurance", true);

        store.upsertDocumentChunks("doc-1", List.of(
                chunk("doc-1:0", meta, 0, 1, "Exact match", new float[]{1f, 0f, 0f}),
                chunk("doc-1:1", meta, 1, 2, "Close match", new float[]{0.8f, 0.6f, 0f}),
                chunk("doc-1:2", meta, 2, 3, "Orthogonal", new float[]{0f, 1f, 0f}),
                chunk("doc-1:3", meta, 3, 4, "Opposite", new float[]{-1f, 0f, 0f})
        ));

        List<RetrievedChunk> results = store.similaritySearch(
                new VectorSearchQuery(new float[]{1f, 0f, 0f}, 2, 0.5)
        );

        assertEquals(2, results.size());
        assertEquals("doc-1:0", results.get(0).chunk().chunkId());
        assertEquals(1.0, results.get(0).similarityScore(), 1e-6);
        assertEquals("doc-1:1", results.get(1).chunk().chunkId());
        assertEquals(0.8, results.get(1).similarityScore(), 1e-6);
    }

    @Test
    void replacesChunksAtomicallyWithoutDuplicatesOnReindex() {
        InMemoryVectorStoreRepository store = new InMemoryVectorStoreRepository();
        DocumentMetadata meta = metadata("doc-1", KnowledgeSource.ICAR, "Crop", true);

        store.upsertDocumentChunks("doc-1", List.of(
                chunk("doc-1:0", meta, 0, 1, "Old chunk 1", new float[]{1f, 0f}),
                chunk("doc-1:1", meta, 1, 2, "Old chunk 2", new float[]{0f, 1f})
        ));
        assertEquals(2, store.countByDocumentId("doc-1"));

        store.upsertDocumentChunks("doc-1", List.of(
                chunk("doc-1:0", meta, 0, 1, "New chunk", new float[]{1f, 0f})
        ));

        assertEquals(1, store.countByDocumentId("doc-1"));
        assertEquals(1L, store.countAll());
        List<RetrievedChunk> results = store.similaritySearch(
                new VectorSearchQuery(new float[]{1f, 0f}, 5, 0.1)
        );
        assertEquals("New chunk", results.get(0).chunk().content());
    }

    @Test
    void filtersOutInactiveDocumentsAndAppliesSourceAndCategoryFilters() {
        InMemoryVectorStoreRepository store = new InMemoryVectorStoreRepository();
        DocumentMetadata activeIcar = metadata("doc-1", KnowledgeSource.ICAR, "Cotton", true);
        DocumentMetadata inactiveImd = metadata("doc-2", KnowledgeSource.IMD, "Weather", false);

        store.upsertDocumentChunks("doc-1", List.of(
                chunk("doc-1:0", activeIcar, 0, 1, "Active ICAR", new float[]{1f, 0f})
        ));
        store.upsertDocumentChunks("doc-2", List.of(
                chunk("doc-2:0", inactiveImd, 0, 1, "Inactive IMD", new float[]{1f, 0f})
        ));

        List<RetrievedChunk> activeOnly = store.similaritySearch(
                new VectorSearchQuery(new float[]{1f, 0f}, 5, 0.5, true, null, null)
        );
        assertEquals(1, activeOnly.size());
        assertEquals("doc-1", activeOnly.get(0).chunk().metadata().documentId());

        List<RetrievedChunk> wrongSource = store.similaritySearch(
                new VectorSearchQuery(new float[]{1f, 0f}, 5, 0.5, true, KnowledgeSource.PM_KISAN, null)
        );
        assertTrue(wrongSource.isEmpty());
    }

    @Test
    void rejectsMismatchedVectorDimensionsOnInsertAndSearch() {
        InMemoryVectorStoreRepository store = new InMemoryVectorStoreRepository();
        DocumentMetadata meta1 = metadata("doc-1", KnowledgeSource.ICAR, "Crop", true);
        DocumentMetadata meta2 = metadata("doc-2", KnowledgeSource.IMD, "Weather", true);

        store.upsertDocumentChunks("doc-1", List.of(
                chunk("doc-1:0", meta1, 0, 1, "Dim 3 chunk", new float[]{1f, 0f, 0f})
        ));

        assertThrows(IllegalArgumentException.class, () -> store.upsertDocumentChunks("doc-2", List.of(
                chunk("doc-2:0", meta2, 0, 1, "Dim 2 chunk", new float[]{1f, 0f})
        )));

        assertThrows(IllegalArgumentException.class, () -> store.similaritySearch(
                new VectorSearchQuery(new float[]{1f, 0f}, 5, 0.5)
        ));
    }

    @Test
    void deletesDocumentChunksAndResetsDimensionWhenEmpty() {
        InMemoryVectorStoreRepository store = new InMemoryVectorStoreRepository();
        DocumentMetadata meta = metadata("doc-1", KnowledgeSource.PM_KISAN, "Scheme", true);
        store.upsertDocumentChunks("doc-1", List.of(
                chunk("doc-1:0", meta, 0, 1, "Content", new float[]{1f, 0f, 0f})
        ));

        assertEquals(1, store.deleteByDocumentId("doc-1"));
        assertEquals(0L, store.countAll());
        assertEquals(Optional.empty(), store.getConfiguredDimension());
    }

    @Test
    void rejectsNullEmptyAndNullElementChunkListsWithoutModifyingStoredChunks() {
        InMemoryVectorStoreRepository store = new InMemoryVectorStoreRepository();
        DocumentMetadata meta = metadata("doc-1", KnowledgeSource.ICAR, "Crop", true);
        VectorChunkRecord validChunk = chunk("doc-1:0", meta, 0, 1, "Initial valid chunk", new float[]{1f, 0f, 0f});
        store.upsertDocumentChunks("doc-1", List.of(validChunk));

        IllegalArgumentException nullListEx = assertThrows(
                IllegalArgumentException.class,
                () -> store.upsertDocumentChunks("doc-1", null)
        );
        assertTrue(nullListEx.getMessage().contains("must not be null or empty"));

        IllegalArgumentException emptyListEx = assertThrows(
                IllegalArgumentException.class,
                () -> store.upsertDocumentChunks("doc-1", List.of())
        );
        assertTrue(emptyListEx.getMessage().contains("must not be null or empty"));

        IllegalArgumentException nullFirstEx = assertThrows(
                IllegalArgumentException.class,
                () -> store.upsertDocumentChunks("doc-1", Collections.singletonList(null))
        );
        assertTrue(nullFirstEx.getMessage().contains("Chunk record must not be null"));

        IllegalArgumentException nullLaterEx = assertThrows(
                IllegalArgumentException.class,
                () -> store.upsertDocumentChunks("doc-1", Arrays.asList(validChunk, null))
        );
        assertTrue(nullLaterEx.getMessage().contains("Chunk record must not be null"));

        assertEquals(1L, store.countAll());
        assertEquals(1, store.countByDocumentId("doc-1"));
        assertEquals(Optional.of(3), store.getConfiguredDimension());
        List<RetrievedChunk> results = store.similaritySearch(
                new VectorSearchQuery(new float[]{1f, 0f, 0f}, 5, 0.5)
        );
        assertEquals(1, results.size());
        assertEquals("Initial valid chunk", results.get(0).chunk().content());
    }

    private DocumentMetadata metadata(String id, KnowledgeSource source, String category, boolean active) {
        LocalDate date = LocalDate.of(2025, 4, 1);
        return new DocumentMetadata(
                id, "Title " + id, source, "https://example.gov.in/" + id,
                category, Language.ENGLISH, date, date, "v1", active, "hash-" + id, 1, Instant.now()
        );
    }

    private VectorChunkRecord chunk(
            String chunkId, DocumentMetadata metadata, int index, int page, String content, float[] embedding
    ) {
        return new VectorChunkRecord(chunkId, metadata, index, page, null, content, embedding);
    }
}
