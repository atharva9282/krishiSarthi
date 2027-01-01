package com.krishisaarthi.backend.knowledge.storage;

import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.dto.VectorSearchQuery;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import com.krishisaarthi.backend.knowledge.model.KnowledgeSource;
import com.krishisaarthi.backend.knowledge.model.Language;
import com.krishisaarthi.backend.knowledge.repository.DocumentMetadataRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class PgVectorStoreRepositoryIntegrationTest {

    private static final int DIM = 768;

    @Autowired
    private DocumentMetadataRepository metadataRepository;

    @Autowired
    private VectorStoreRepository vectorStoreRepository;

    @Test
    void persistsNullableMetadataPdfBytesVectorsAndRanksCosineSimilarity() {
        String docId = "it-" + UUID.randomUUID();
        byte[] samplePdfBytes = "%PDF-1.4 integration-test".getBytes(StandardCharsets.US_ASCII);
        String uniqueCategory = "IT-Category-" + UUID.randomUUID();
        DocumentMetadata metadata = new DocumentMetadata(
                docId,
                "Integration Test Guidelines",
                KnowledgeSource.MOAFW,
                null,
                uniqueCategory,
                Language.ENGLISH,
                null,
                LocalDate.of(2026, 12, 30),
                "2025-26",
                true,
                "f".repeat(64),
                2,
                Instant.now()
        );

        metadataRepository.saveWithContent(metadata, "it-test.pdf", samplePdfBytes);

        Optional<DocumentMetadata> loaded = metadataRepository.findById(docId);
        assertTrue(loaded.isPresent());
        assertEquals(KnowledgeSource.MOAFW, loaded.get().source());
        assertNull(loaded.get().officialSourceUrl());
        assertNull(loaded.get().publicationDate());
        assertArrayEquals(samplePdfBytes, metadataRepository.findFileContentById(docId).orElseThrow());

        float[] exact = basisVector(0);
        float[] partial = twoHotVector(0, 0.6f, 1, 0.8f);
        vectorStoreRepository.upsertDocumentChunks(docId, List.of(
                new VectorChunkRecord(docId + ":0", metadata, 0, 12, "S1", "Exact chunk", exact),
                new VectorChunkRecord(docId + ":1", metadata, 1, 15, "S2", "Partial chunk", partial)
        ));
        assertEquals(2, vectorStoreRepository.countByDocumentId(docId));

        List<RetrievedChunk> unfiltered = vectorStoreRepository.similaritySearch(
                new VectorSearchQuery(exact, 2, -1.0, true, KnowledgeSource.MOAFW, uniqueCategory)
        );
        assertEquals(2, unfiltered.size());
        assertEquals(docId + ":0", unfiltered.get(0).chunk().chunkId());
        assertEquals(12, unfiltered.get(0).chunk().pageNumber());
        assertEquals(1.0, unfiltered.get(0).similarityScore(), 1e-5);
        assertEquals(docId + ":1", unfiltered.get(1).chunk().chunkId());
        assertEquals(15, unfiltered.get(1).chunk().pageNumber());
        assertEquals(0.6, unfiltered.get(1).similarityScore(), 1e-5);

        List<RetrievedChunk> filtered = vectorStoreRepository.similaritySearch(
                new VectorSearchQuery(exact, 5, 0.65, true, KnowledgeSource.MOAFW, uniqueCategory)
        );
        assertEquals(1, filtered.size());
        assertEquals(docId + ":0", filtered.get(0).chunk().chunkId());

        assertTrue(metadataRepository.deleteById(docId));
        assertEquals(0, vectorStoreRepository.countByDocumentId(docId));
    }

    private static float[] basisVector(int index) {
        float[] v = new float[DIM];
        v[index] = 1.0f;
        return v;
    }

    private static float[] twoHotVector(int i1, float v1, int i2, float v2) {
        float[] v = new float[DIM];
        v[i1] = v1;
        v[i2] = v2;
        return v;
    }
}
