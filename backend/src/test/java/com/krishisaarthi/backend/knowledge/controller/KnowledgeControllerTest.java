package com.krishisaarthi.backend.knowledge.controller;

import com.krishisaarthi.backend.common.exception.GlobalExceptionHandler;
import com.krishisaarthi.backend.common.exception.ResourceNotFoundException;
import com.krishisaarthi.backend.knowledge.dto.DocumentSummaryDto;
import com.krishisaarthi.backend.knowledge.dto.IngestDocumentMetadata;
import com.krishisaarthi.backend.knowledge.dto.IngestDocumentResponse;
import com.krishisaarthi.backend.knowledge.service.KnowledgeDocumentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class KnowledgeControllerTest {

    @Mock
    private KnowledgeDocumentService knowledgeDocumentService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new KnowledgeController(knowledgeDocumentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void ingestsValidPdfAndReturnsCreatedApiResponse() throws Exception {
        DocumentSummaryDto summary = sampleSummary("doc-1");
        when(knowledgeDocumentService.ingestPdf(
                any(byte[].class), anyString(), anyString(), any(IngestDocumentMetadata.class)
        )).thenReturn(new IngestDocumentResponse(summary, false, 3));

        MockMultipartFile file = new MockMultipartFile(
                "file", "pmfby.pdf", "application/pdf", "%PDF-1.7 sample".getBytes(StandardCharsets.US_ASCII)
        );

        mockMvc.perform(multipart("/api/v1/knowledge/documents")
                        .file(file)
                        .param("title", "PMFBY Guidelines")
                        .param("sourceName", "PMFBY")
                        .param("officialSourceUrl", "https://pmfby.gov.in/doc")
                        .param("category", "Crop Insurance")
                        .param("language", "en")
                        .param("publicationDate", "2025-01-10")
                        .param("lastVerifiedDate", "2025-06-15")
                        .param("documentVersion", "v1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.deduplicated").value(false))
                .andExpect(jsonPath("$.data.chunksIndexed").value(3))
                .andExpect(jsonPath("$.data.document.documentId").value("doc-1"));
    }

    @Test
    void rejectsEmptyPdfUploadWithBadRequest() throws Exception {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]
        );

        mockMvc.perform(multipart("/api/v1/knowledge/documents")
                        .file(emptyFile)
                        .param("title", "Empty PDF")
                        .param("sourceName", "ICAR")
                        .param("officialSourceUrl", "https://icar.org.in/doc")
                        .param("category", "Advisory")
                        .param("language", "en")
                        .param("publicationDate", "2025-01-10")
                        .param("lastVerifiedDate", "2025-06-15")
                        .param("documentVersion", "v1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rejectsInvalidPdfWithBadRequest() throws Exception {
        when(knowledgeDocumentService.ingestPdf(
                any(byte[].class), anyString(), anyString(), any(IngestDocumentMetadata.class)
        )).thenThrow(new IllegalArgumentException("Uploaded file is not a valid PDF document"));

        MockMultipartFile invalidFile = new MockMultipartFile(
                "file", "bad.pdf", "application/pdf", "not-a-pdf".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/knowledge/documents")
                        .file(invalidFile)
                        .param("title", "Bad PDF")
                        .param("sourceName", "ICAR")
                        .param("officialSourceUrl", "https://icar.org.in/doc")
                        .param("category", "Advisory")
                        .param("language", "en")
                        .param("publicationDate", "2025-01-10")
                        .param("lastVerifiedDate", "2025-06-15")
                        .param("documentVersion", "v1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Uploaded file is not a valid PDF document"));
    }

    @Test
    void listsAndRetrievesDocumentsAndReturns404ForMissingId() throws Exception {
        when(knowledgeDocumentService.listDocuments(false)).thenReturn(List.of(sampleSummary("doc-1")));
        when(knowledgeDocumentService.getDocument("doc-1")).thenReturn(sampleSummary("doc-1"));
        when(knowledgeDocumentService.getDocument("missing"))
                .thenThrow(new ResourceNotFoundException("Knowledge document not found with ID: missing"));

        mockMvc.perform(get("/api/v1/knowledge/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].documentId").value("doc-1"));

        mockMvc.perform(get("/api/v1/knowledge/documents/doc-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.sourceName").value("PMFBY"));

        mockMvc.perform(get("/api/v1/knowledge/documents/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private DocumentSummaryDto sampleSummary(String id) {
        return new DocumentSummaryDto(
                id,
                "PMFBY Guidelines",
                "PMFBY",
                "https://pmfby.gov.in/doc",
                "Crop Insurance",
                "en",
                LocalDate.of(2025, 1, 10),
                LocalDate.of(2025, 6, 15),
                "v1",
                true,
                3,
                "checksum",
                Instant.now()
        );
    }
}
