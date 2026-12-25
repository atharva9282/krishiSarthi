package com.krishisaarthi.backend.knowledge.service;

import com.krishisaarthi.backend.knowledge.dto.DocumentChunk;
import com.krishisaarthi.backend.knowledge.dto.ExtractedPdfDocument;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Orchestrates database-independent PDF text extraction and chunking.
 */
@Service
public class DocumentIngestionService {

    private final PdfTextExtractorService pdfTextExtractorService;
    private final ChunkingService chunkingService;

    public DocumentIngestionService(
            PdfTextExtractorService pdfTextExtractorService,
            ChunkingService chunkingService
    ) {
        this.pdfTextExtractorService = pdfTextExtractorService;
        this.chunkingService = chunkingService;
    }

    /**
     * Extracts text from a PDF byte array and splits it into overlapping chunks.
     *
     * @param pdfBytes raw PDF bytes
     * @param fileName original PDF file name
     * @return immutable list of document chunks preserving 1-based PDF page numbers
     */
    public List<DocumentChunk> ingest(byte[] pdfBytes, String fileName) {
        ExtractedPdfDocument extractedDocument = pdfTextExtractorService.extract(pdfBytes, fileName);
        return chunkingService.chunk(extractedDocument);
    }
}
