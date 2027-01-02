package com.krishisaarthi.backend.assistant.service;

import com.krishisaarthi.backend.assistant.dto.CitationDto;
import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import com.krishisaarthi.backend.knowledge.model.KnowledgeSource;
import com.krishisaarthi.backend.knowledge.model.Language;
import com.krishisaarthi.backend.knowledge.repository.InMemoryDocumentMetadataRepository;
import com.krishisaarthi.backend.knowledge.service.EmbeddingService;
import com.krishisaarthi.backend.knowledge.storage.InMemoryVectorStoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.embedding.EmbeddingModel;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RagRetrievalServiceTest {

    @Mock
    private EmbeddingModel embeddingModel;

    private InMemoryDocumentMetadataRepository metadataRepository;
    private InMemoryVectorStoreRepository vectorStoreRepository;
    private RagRetrievalService retrievalService;
    private CitationValidator citationValidator;

    @BeforeEach
    void setUp() {
        metadataRepository = new InMemoryDocumentMetadataRepository();
        vectorStoreRepository = new InMemoryVectorStoreRepository();
        retrievalService = new RagRetrievalService(
                new EmbeddingService(embeddingModel),
                vectorStoreRepository,
                metadataRepository,
                5,
                0.65
        );
        citationValidator = new CitationValidator();
    }

    @Test
    void excludesCandidateWhenMetadataIsMissingFromRepository() {
        DocumentMetadata snapshotOnly = metadata(
                "orphan-doc", "Orphan Circular", "https://pmfby.gov.in/orphan",
                LocalDate.of(2025, 6, 1), true
        );
        // Intentionally store vector chunk without registering metadata in metadataRepository
        vectorStoreRepository.upsertDocumentChunks("orphan-doc", List.of(
                new VectorChunkRecord("orphan-doc:0", snapshotOnly, 0, 1, "S1", "Orphan content", new float[]{1f, 0f})
        ));
        when(embeddingModel.embed("orphan query")).thenReturn(new float[]{1f, 0f});

        RetrievalResult result = retrievalService.retrieve("orphan query");

        assertTrue(result.validChunks().isEmpty());
        assertEquals(1, result.rawMatchCount());
        assertEquals(1, result.filteredOutCount());
        assertEquals(0.0, result.topSimilarityScore());
    }

    @Test
    void excludesDeletedDocumentAndPreventsCitation() {
        DocumentMetadata doc = metadata(
                "doc-del", "Old PMFBY Guide", "https://pmfby.gov.in/old",
                LocalDate.of(2025, 5, 1), true
        );
        metadataRepository.save(doc);
        vectorStoreRepository.upsertDocumentChunks("doc-del", List.of(
                new VectorChunkRecord("doc-del:0", doc, 0, 2, "Premium", "Kharif premium is 2%", new float[]{1f, 0f})
        ));
        // Simulate deletion from metadata repository while vector chunk still lingers
        metadataRepository.deleteById("doc-del");
        when(embeddingModel.embed("PMFBY premium")).thenReturn(new float[]{1f, 0f});

        RetrievalResult result = retrievalService.retrieve("PMFBY premium");
        Map<String, RetrievedChunk> evidenceMap = citationValidator.indexEvidence(result.validChunks());
        List<CitationDto> citations = citationValidator.validateCitations(
                List.of("EVIDENCE_1"), evidenceMap, LocalDate.now()
        );

        assertTrue(result.validChunks().isEmpty());
        assertEquals(1, result.filteredOutCount());
        assertTrue(citations.isEmpty());
    }

    @Test
    void returnsLatestMetadataAndUsesItInCitationsWhenUpdated() {
        DocumentMetadata staleSnapshot = metadata(
                "doc-upd", "Old Title", "https://pmfby.gov.in/old-url",
                LocalDate.of(2025, 1, 15), true
        );
        DocumentMetadata refreshedMetadata = metadata(
                "doc-upd", "Updated Title 2025", "https://pmfby.gov.in/new-official-url",
                LocalDate.of(2025, 10, 20), true
        );
        vectorStoreRepository.upsertDocumentChunks("doc-upd", List.of(
                new VectorChunkRecord("doc-upd:0", staleSnapshot, 0, 5, "Claim", "Updated content", new float[]{1f, 0f})
        ));
        metadataRepository.save(refreshedMetadata);
        when(embeddingModel.embed("PMFBY claim")).thenReturn(new float[]{0.9f, 0.1f});

        RetrievalResult result = retrievalService.retrieve("PMFBY claim");

        assertEquals(1, result.validChunks().size());
        RetrievedChunk returned = result.validChunks().get(0);
        assertEquals("Updated Title 2025", returned.chunk().metadata().title());
        assertEquals("https://pmfby.gov.in/new-official-url", returned.chunk().metadata().officialSourceUrl());
        assertEquals(LocalDate.of(2025, 10, 20), returned.chunk().metadata().lastVerifiedDate());
        assertEquals(5, returned.chunk().pageNumber());
        assertEquals("Claim", returned.chunk().section());
        assertEquals("Updated content", returned.chunk().content());

        Map<String, RetrievedChunk> evidenceMap = citationValidator.indexEvidence(result.validChunks());
        List<CitationDto> citations = citationValidator.validateCitations(
                List.of("EVIDENCE_1"), evidenceMap, LocalDate.of(2025, 12, 1)
        );
        assertEquals(1, citations.size());
        assertEquals("Updated Title 2025", citations.get(0).documentTitle());
        assertEquals("https://pmfby.gov.in/new-official-url", citations.get(0).sourceUrl());
        assertEquals(LocalDate.of(2025, 10, 20), citations.get(0).lastVerifiedDate());
    }

    @Test
    void excludesCandidateWhenUpdatedMetadataBecomesInactive() {
        DocumentMetadata activeSnapshot = metadata(
                "doc-act", "Circular", "https://icar.org.in/circular",
                LocalDate.of(2025, 4, 1), true
        );
        DocumentMetadata deactivated = metadata(
                "doc-act", "Circular", "https://icar.org.in/circular",
                LocalDate.of(2025, 4, 1), false
        );
        vectorStoreRepository.upsertDocumentChunks("doc-act", List.of(
                new VectorChunkRecord("doc-act:0", activeSnapshot, 0, 1, null, "Advisory text", new float[]{1f, 0f})
        ));
        metadataRepository.save(deactivated);
        when(embeddingModel.embed("ICAR advisory")).thenReturn(new float[]{1f, 0f});

        RetrievalResult result = retrievalService.retrieve("ICAR advisory");

        assertTrue(result.validChunks().isEmpty());
        assertEquals(1, result.filteredOutCount());
    }

    @Test
    void performsNormalRetrievalForValidMetadata() {
        DocumentMetadata validDoc = metadata(
                "doc-ok", "PM-KISAN Guide", "https://pmkisan.gov.in/guide",
                LocalDate.of(2025, 6, 1), true
        );
        metadataRepository.save(validDoc);
        vectorStoreRepository.upsertDocumentChunks("doc-ok", List.of(
                new VectorChunkRecord("doc-ok:0", validDoc, 0, 3, "Benefits", "Annual benefit Rs 6000", new float[]{1f, 0f})
        ));
        when(embeddingModel.embed("PM-KISAN benefit")).thenReturn(new float[]{0.8f, 0.6f});

        RetrievalResult result = retrievalService.retrieve("PM-KISAN benefit");

        assertEquals(1, result.validChunks().size());
        assertEquals(0, result.filteredOutCount());
        assertEquals(0.8, result.topSimilarityScore(), 1e-6);
        assertEquals("PM-KISAN Guide", result.validChunks().get(0).chunk().metadata().title());
    }

    @Test
    void supportsUnfilteredTopKOverrideAndPreservesDescendingRanking() {
        DocumentMetadata doc = metadata(
                "doc-rank", "Agri Stack Guide", "https://moafw.gov.in/agristack",
                LocalDate.of(2025, 6, 1), true
        );
        metadataRepository.save(doc);
        vectorStoreRepository.upsertDocumentChunks("doc-rank", List.of(
                new VectorChunkRecord("doc-rank:0", doc, 0, 1, "Low", "Low match", new float[]{0.3f, 0.953939f}),
                new VectorChunkRecord("doc-rank:1", doc, 1, 2, "High", "High match", new float[]{1.0f, 0.0f}),
                new VectorChunkRecord("doc-rank:2", doc, 2, 3, "Mid", "Mid match", new float[]{0.6f, 0.8f})
        ));
        when(embeddingModel.embed("agri stack")).thenReturn(new float[]{1.0f, 0.0f});

        RetrievalResult unfilteredTop2 = retrievalService.retrieve("agri stack", 2, -1.0);
        assertEquals(2, unfilteredTop2.validChunks().size());
        assertEquals("doc-rank:1", unfilteredTop2.validChunks().get(0).chunk().chunkId());
        assertEquals(2, unfilteredTop2.validChunks().get(0).chunk().pageNumber());
        assertEquals(1.0, unfilteredTop2.validChunks().get(0).similarityScore(), 1e-6);
        assertEquals("doc-rank:2", unfilteredTop2.validChunks().get(1).chunk().chunkId());
        assertEquals(3, unfilteredTop2.validChunks().get(1).chunk().pageNumber());
        assertEquals(0.6, unfilteredTop2.validChunks().get(1).similarityScore(), 1e-5);
        assertTrue(unfilteredTop2.validChunks().get(1).similarityScore() < 0.65);

        RetrievalResult defaultFiltered = retrievalService.retrieve("agri stack");
        assertEquals(1, defaultFiltered.validChunks().size());
        assertEquals("doc-rank:1", defaultFiltered.validChunks().get(0).chunk().chunkId());
    }

    @Test
    void returnsEmptyResultForEmptyKnowledgeBaseAndRejectsInvalidInputs() {
        RetrievalResult empty = retrievalService.retrieve("any question", 5, -1.0);
        assertTrue(empty.knowledgeBaseEmpty());
        assertTrue(empty.validChunks().isEmpty());

        assertThrows(IllegalArgumentException.class, () -> retrievalService.retrieve("   "));
        assertThrows(IllegalArgumentException.class, () -> retrievalService.retrieve("valid", 0, -1.0));
        assertThrows(IllegalArgumentException.class, () -> retrievalService.retrieve("valid", 5, 1.5));
        assertThrows(IllegalArgumentException.class, () -> retrievalService.retrieve("valid", 5, Double.NaN));
    }

    private DocumentMetadata metadata(
            String id, String title, String url, LocalDate verifiedDate, boolean active
    ) {
        return new DocumentMetadata(
                id, title, KnowledgeSource.PMFBY, url, "Crop Insurance",
                Language.ENGLISH, LocalDate.of(2025, 1, 1), verifiedDate,
                "v1", active, "checksum-" + id, 1, Instant.now()
        );
    }
}
