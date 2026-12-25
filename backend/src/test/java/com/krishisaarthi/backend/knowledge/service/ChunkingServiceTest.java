package com.krishisaarthi.backend.knowledge.service;

import com.krishisaarthi.backend.knowledge.dto.DocumentChunk;
import com.krishisaarthi.backend.knowledge.dto.ExtractedPdfDocument;
import com.krishisaarthi.backend.knowledge.dto.ExtractedPdfPage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkingServiceTest {

    @Test
    void usesDefaultChunkSizeAndOverlap() {
        ChunkingService service = new ChunkingService();

        assertEquals(3000, service.getChunkSize());
        assertEquals(400, service.getChunkOverlap());
    }

    @Test
    void returnsSingleChunkWhenPageIsSmallerThanChunkSize() {
        ChunkingService service = new ChunkingService(100, 20);
        ExtractedPdfDocument document = documentWithPages(
                new ExtractedPdfPage(1, "PM-KISAN provides Rs 6000 annual income support.")
        );

        List<DocumentChunk> chunks = service.chunk(document);

        assertEquals(1, chunks.size());
        assertEquals(0, chunks.get(0).chunkIndex());
        assertEquals(1, chunks.get(0).pageNumber());
        assertEquals("PM-KISAN provides Rs 6000 annual income support.", chunks.get(0).content());
    }

    @Test
    void splitsLongPageIntoMultipleChunks() {
        ChunkingService service = new ChunkingService(10, 2);
        String text = "0123456789ABCDEFGHIJ";
        ExtractedPdfDocument document = documentWithPages(new ExtractedPdfPage(1, text));

        List<DocumentChunk> chunks = service.chunk(document);

        assertEquals(3, chunks.size());
        assertEquals(new DocumentChunk(0, 1, "0123456789"), chunks.get(0));
        assertEquals(new DocumentChunk(1, 1, "89ABCDEFGH"), chunks.get(1));
        assertEquals(new DocumentChunk(2, 1, "GHIJ"), chunks.get(2));
        for (DocumentChunk chunk : chunks) {
            assertTrue(chunk.content().length() <= 10);
        }
    }

    @Test
    void preservesExactOverlapBetweenConsecutiveChunks() {
        int chunkSize = 12;
        int overlap = 4;
        ChunkingService service = new ChunkingService(chunkSize, overlap);
        String text = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        ExtractedPdfDocument document = documentWithPages(new ExtractedPdfPage(1, text));

        List<DocumentChunk> chunks = service.chunk(document);

        assertTrue(chunks.size() >= 2);
        for (int i = 0; i < chunks.size() - 1; i++) {
            String current = chunks.get(i).content();
            String next = chunks.get(i + 1).content();
            String expectedOverlap = current.substring(current.length() - overlap);
            assertEquals(expectedOverlap, next.substring(0, overlap));
        }
    }

    @Test
    void preservesOriginalPageNumbersAcrossMultiplePages() {
        ChunkingService service = new ChunkingService(10, 2);
        ExtractedPdfDocument document = documentWithPages(
                new ExtractedPdfPage(1, "0123456789ABCDEF"),
                new ExtractedPdfPage(2, "Short p2"),
                new ExtractedPdfPage(3, "P3-CONTENT-EXTRA")
        );

        List<DocumentChunk> chunks = service.chunk(document);

        assertEquals(5, chunks.size());
        assertEquals(0, chunks.get(0).chunkIndex());
        assertEquals(1, chunks.get(0).pageNumber());
        assertEquals(1, chunks.get(1).chunkIndex());
        assertEquals(1, chunks.get(1).pageNumber());
        assertEquals(2, chunks.get(2).chunkIndex());
        assertEquals(2, chunks.get(2).pageNumber());
        assertEquals(3, chunks.get(3).chunkIndex());
        assertEquals(3, chunks.get(3).pageNumber());
        assertEquals(4, chunks.get(4).chunkIndex());
        assertEquals(3, chunks.get(4).pageNumber());
    }

    @Test
    void skipsBlankPagesWithoutLosingSubsequentPageNumbers() {
        ChunkingService service = new ChunkingService(50, 10);
        ExtractedPdfDocument document = documentWithPages(
                new ExtractedPdfPage(1, ""),
                new ExtractedPdfPage(2, "   \n\t  "),
                new ExtractedPdfPage(3, null),
                new ExtractedPdfPage(4, "ICAR Kharif soybean advisory.")
        );

        List<DocumentChunk> chunks = service.chunk(document);

        assertEquals(1, chunks.size());
        assertEquals(0, chunks.get(0).chunkIndex());
        assertEquals(4, chunks.get(0).pageNumber());
        assertEquals("ICAR Kharif soybean advisory.", chunks.get(0).content());
    }

    @Test
    void terminatesSafelyWhenOverlapIsOneLessThanChunkSize() {
        ChunkingService service = new ChunkingService(3, 2);
        ExtractedPdfDocument document = documentWithPages(new ExtractedPdfPage(1, "ABCDE"));

        List<DocumentChunk> chunks = service.chunk(document);

        assertEquals(3, chunks.size());
        assertEquals("ABC", chunks.get(0).content());
        assertEquals("BCD", chunks.get(1).content());
        assertEquals("CDE", chunks.get(2).content());
    }

    @Test
    void rejectsInvalidChunkSizeAndOverlapConfigurations() {
        assertThrows(IllegalArgumentException.class, () -> new ChunkingService(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ChunkingService(-10, 0));
        assertThrows(IllegalArgumentException.class, () -> new ChunkingService(10, -1));
        assertThrows(IllegalArgumentException.class, () -> new ChunkingService(10, 10));
        assertThrows(IllegalArgumentException.class, () -> new ChunkingService(10, 15));
    }

    @Test
    void rejectsNullDocument() {
        ChunkingService service = new ChunkingService();

        assertThrows(IllegalArgumentException.class, () -> service.chunk(null));
    }

    private ExtractedPdfDocument documentWithPages(ExtractedPdfPage... pages) {
        List<ExtractedPdfPage> pageList = List.of(pages);
        return new ExtractedPdfDocument("sample.pdf", pageList.size(), pageList, "");
    }
}
