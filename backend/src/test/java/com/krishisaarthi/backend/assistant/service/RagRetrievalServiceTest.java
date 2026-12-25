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
