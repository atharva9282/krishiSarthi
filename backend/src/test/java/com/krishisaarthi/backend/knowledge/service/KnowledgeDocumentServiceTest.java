package com.krishisaarthi.backend.knowledge.service;

import com.krishisaarthi.backend.common.exception.ResourceNotFoundException;
import com.krishisaarthi.backend.knowledge.dto.DocumentSummaryDto;
import com.krishisaarthi.backend.knowledge.dto.IngestDocumentMetadata;
import com.krishisaarthi.backend.knowledge.dto.IngestDocumentResponse;
import com.krishisaarthi.backend.knowledge.repository.InMemoryDocumentMetadataRepository;
import com.krishisaarthi.backend.knowledge.storage.InMemoryVectorStoreRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.embedding.EmbeddingModel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeDocumentServiceTest {

    @Mock
    private EmbeddingModel embeddingModel;

    private InMemoryDocumentMetadataRepository metadataRepository;
    private InMemoryVectorStoreRepository vectorStoreRepository;
    private KnowledgeDocumentService knowledgeDocumentService;

    @BeforeEach
    void setUp() {
        metadataRepository = new InMemoryDocumentMetadataRepository();
        vectorStoreRepository = new InMemoryVectorStoreRepository();
        knowledgeDocumentService = new KnowledgeDocumentService(
                new DocumentIngestionService(new PdfTextExtractorService(), new ChunkingService()),
                new EmbeddingService(embeddingModel),
                metadataRepository,
                vectorStoreRepository
        );
    }

    @Test
    void ingestsValidPdfAndIndexesChunksAndMetadata() throws IOException {
        byte[] pdfBytes = createPdf("PMFBY Kharif premium is 2 percent.");
        when(embeddingModel.embed(anyList())).thenReturn(List.of(new float[]{1f, 0f, 0f}));

        IngestDocumentResponse response = knowledgeDocumentService.ingestPdf(
                pdfBytes, "pmfby.pdf", "application/pdf", validMetadata(null, "PMFBY")
        );

        assertFalse(response.deduplicated());
        assertEquals(1, response.chunksIndexed());
        assertEquals("PMFBY", response.document().sourceName());
        assertEquals(1L, vectorStoreRepository.countAll());
        DocumentSummaryDto fetched = knowledgeDocumentService.getDocument(response.document().documentId());
        assertEquals(response.document().documentId(), fetched.documentId());
    }

    @Test
    void deduplicatesIdenticalActivePdfWithoutReEmbedding() throws IOException {
        byte[] pdfBytes = createPdf("PM-KISAN annual support is Rs 6000.");
        when(embeddingModel.embed(anyList())).thenReturn(List.of(new float[]{0.5f, 0.5f}));

        IngestDocumentResponse first = knowledgeDocumentService.ingestPdf(
                pdfBytes, "pmkisan.pdf", "application/pdf", validMetadata(null, "PM-KISAN")
        );
        IngestDocumentResponse second = knowledgeDocumentService.ingestPdf(
                pdfBytes, "pmkisan-copy.pdf", "application/pdf", validMetadata(null, "PM-KISAN")
        );

        assertFalse(first.deduplicated());
        assertTrue(second.deduplicated());
        assertEquals(0, second.chunksIndexed());
        assertEquals(first.document().documentId(), second.document().documentId());
        verify(embeddingModel, times(1)).embed(anyList());
    }

    @Test
    void replacesChunksWhenExplicitDocumentIdIsReindexed() throws IOException {
        byte[] v1 = createPdf("Version 1 text");
        byte[] v2 = createPdf("Version 2 updated text");
        when(embeddingModel.embed(anyList()))
                .thenReturn(List.of(new float[]{1f, 0f}))
                .thenReturn(List.of(new float[]{0f, 1f}));

        knowledgeDocumentService.ingestPdf(v1, "v1.pdf", "application/pdf", validMetadata("doc-42", "ICAR"));
        IngestDocumentResponse replaced = knowledgeDocumentService.ingestPdf(
                v2, "v2.pdf", "application/pdf", validMetadata("doc-42", "ICAR")
        );

        assertFalse(replaced.deduplicated());
        assertEquals(1L, vectorStoreRepository.countAll());
        assertEquals(1, vectorStoreRepository.countByDocumentId("doc-42"));
    }

    @Test
    void rejectsInvalidUploadsAndMetadata() throws IOException {
        byte[] validPdf = createPdf("Valid content");

        assertThrows(IllegalArgumentException.class, () -> knowledgeDocumentService.ingestPdf(
                new byte[0], "empty.pdf", "application/pdf", validMetadata(null, "ICAR")
        ));
        assertThrows(IllegalArgumentException.class, () -> knowledgeDocumentService.ingestPdf(
                validPdf, "notes.txt", "application/pdf", validMetadata(null, "ICAR")
        ));
        assertThrows(IllegalArgumentException.class, () -> knowledgeDocumentService.ingestPdf(
                validPdf, "notes.pdf", "text/plain", validMetadata(null, "ICAR")
        ));
        assertThrows(IllegalArgumentException.class, () -> knowledgeDocumentService.ingestPdf(
                "not a pdf".getBytes(StandardCharsets.UTF_8), "fake.pdf", "application/pdf", validMetadata(null, "ICAR")
        ));
        assertThrows(IllegalArgumentException.class, () -> knowledgeDocumentService.ingestPdf(
                validPdf, "bad-source.pdf", "application/pdf", validMetadata(null, "UNVERIFIED_SOURCE")
        ));
        IngestDocumentMetadata futureDate = new IngestDocumentMetadata(
                null, "Title", "ICAR", "https://icar.org.in/doc", "Crop",
                "en", LocalDate.of(2025, 1, 1), LocalDate.now().plusDays(1), "v1", true
        );
        assertThrows(IllegalArgumentException.class, () -> knowledgeDocumentService.ingestPdf(
                validPdf, "future.pdf", "application/pdf", futureDate
        ));
    }

    @Test
    void throwsResourceNotFoundForUnknownDocumentId() {
        assertThrows(ResourceNotFoundException.class, () -> knowledgeDocumentService.getDocument("missing-id"));
    }

    private IngestDocumentMetadata validMetadata(String documentId, String source) {
        return new IngestDocumentMetadata(
                documentId,
                "Official Scheme Guide",
                source,
                "https://pmfby.gov.in/official-guide",
                "Crop Insurance",
                "en",
                LocalDate.of(2025, 1, 10),
                LocalDate.of(2025, 6, 15),
                "2025-v1",
                true
        );
    }

    private byte[] createPdf(String text) throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(font, 12);
                content.newLineAtOffset(50, 700);
                content.showText(text);
                content.endText();
            }
            document.save(outputStream);
            return outputStream.toByteArray();
        }
    }
}
