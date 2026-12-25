package com.krishisaarthi.backend.knowledge.service;

import com.krishisaarthi.backend.knowledge.dto.DocumentChunk;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentIngestionServiceTest {

    private final PdfTextExtractorService extractorService = new PdfTextExtractorService();

    @Test
    void ingestsValidMultiPagePdf() throws IOException {
        DocumentIngestionService ingestionService =
                new DocumentIngestionService(extractorService, new ChunkingService());
        byte[] pdfBytes = createPdfWithPages(
                "PMFBY covers crop loss due to natural calamities.",
                "PM-KISAN provides Rs 6000 annual income support."
        );

        List<DocumentChunk> chunks = ingestionService.ingest(pdfBytes, "schemes.pdf");

        assertEquals(2, chunks.size());
        assertEquals(0, chunks.get(0).chunkIndex());
        assertEquals("PMFBY covers crop loss due to natural calamities.", chunks.get(0).content());
        assertEquals(1, chunks.get(1).chunkIndex());
        assertEquals("PM-KISAN provides Rs 6000 annual income support.", chunks.get(1).content());
    }

    @Test
    void returnsChunksWithCorrectPageNumbersWhenBlankPageIsPresent() throws IOException {
        DocumentIngestionService ingestionService =
                new DocumentIngestionService(extractorService, new ChunkingService());
        byte[] pdfBytes = createPdfWithPages(
                "ICAR cotton advisory for Kharif.",
                "",
                "IMD monsoon rainfall update."
        );

        List<DocumentChunk> chunks = ingestionService.ingest(pdfBytes, "advisory.pdf");

        assertEquals(2, chunks.size());
        assertEquals(0, chunks.get(0).chunkIndex());
        assertEquals(1, chunks.get(0).pageNumber());
        assertEquals(1, chunks.get(1).chunkIndex());
        assertEquals(3, chunks.get(1).pageNumber());
    }

    @Test
    void propagatesInvalidPdfException() {
        DocumentIngestionService ingestionService =
                new DocumentIngestionService(extractorService, new ChunkingService());
        byte[] invalidBytes = "not a valid pdf".getBytes(StandardCharsets.UTF_8);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ingestionService.ingest(invalidBytes, "invalid.pdf")
        );
        assertTrue(exception.getMessage().contains("invalid or corrupted PDF document"));
    }

    @Test
    void propagatesEmptyPdfInputExceptions() {
        DocumentIngestionService ingestionService =
                new DocumentIngestionService(extractorService, new ChunkingService());

        IllegalArgumentException nullException = assertThrows(
                IllegalArgumentException.class,
                () -> ingestionService.ingest(null, "empty.pdf")
        );
        assertTrue(nullException.getMessage().contains("must not be null or empty"));

        IllegalArgumentException emptyException = assertThrows(
                IllegalArgumentException.class,
                () -> ingestionService.ingest(new byte[0], "empty.pdf")
        );
        assertTrue(emptyException.getMessage().contains("must not be null or empty"));
    }

    @Test
    void handlesMultiplePagesRequiringMultipleChunks() throws IOException {
        DocumentIngestionService ingestionService =
                new DocumentIngestionService(extractorService, new ChunkingService(25, 5));
        String pageOne = "ICAR wheat sowing advisory for Rabi season";
        String pageTwo = "PMFBY claim deadline is within 72 hours";
        byte[] pdfBytes = createPdfWithPages(pageOne, pageTwo);

        List<DocumentChunk> chunks = ingestionService.ingest(pdfBytes, "multi-chunk.pdf");

        assertEquals(4, chunks.size());
        assertEquals(0, chunks.get(0).chunkIndex());
        assertEquals(1, chunks.get(0).pageNumber());
        assertEquals(1, chunks.get(1).chunkIndex());
        assertEquals(1, chunks.get(1).pageNumber());
        assertEquals(2, chunks.get(2).chunkIndex());
        assertEquals(2, chunks.get(2).pageNumber());
        assertEquals(3, chunks.get(3).chunkIndex());
        assertEquals(2, chunks.get(3).pageNumber());
        for (DocumentChunk chunk : chunks) {
            assertTrue(chunk.content().length() <= 25);
        }
    }

    private byte[] createPdfWithPages(String... pageTexts) throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            for (String text : pageTexts) {
                PDPage page = new PDPage();
                document.addPage(page);
                if (text != null && !text.isEmpty()) {
                    try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                        contentStream.beginText();
                        contentStream.setFont(font, 12);
                        contentStream.newLineAtOffset(50, 700);
                        contentStream.showText(text);
                        contentStream.endText();
                    }
                }
            }

            document.save(outputStream);
            return outputStream.toByteArray();
        }
    }
}
