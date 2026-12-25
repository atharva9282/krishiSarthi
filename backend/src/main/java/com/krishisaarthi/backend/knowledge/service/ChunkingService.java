package com.krishisaarthi.backend.knowledge.service;

import com.krishisaarthi.backend.knowledge.dto.DocumentChunk;
import com.krishisaarthi.backend.knowledge.dto.ExtractedPdfDocument;
import com.krishisaarthi.backend.knowledge.dto.ExtractedPdfPage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits extracted PDF pages into overlapping character-based chunks while preserving
 * each chunk's original 1-based PDF page number.
 */
@Service
public class ChunkingService {

    public static final int DEFAULT_CHUNK_SIZE = 3000;
    public static final int DEFAULT_CHUNK_OVERLAP = 400;

    private final int chunkSize;
    private final int chunkOverlap;

    @Autowired
    public ChunkingService() {
        this(DEFAULT_CHUNK_SIZE, DEFAULT_CHUNK_OVERLAP);
    }

    public ChunkingService(int chunkSize, int chunkOverlap) {
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("Chunk size must be positive");
        }
        if (chunkOverlap < 0) {
            throw new IllegalArgumentException("Chunk overlap must be non-negative");
        }
        if (chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException("Chunk overlap must be smaller than chunk size");
        }
        this.chunkSize = chunkSize;
        this.chunkOverlap = chunkOverlap;
    }

    /**
     * Splits all non-blank pages of an extracted PDF document into immutable chunks.
     *
     * @param document extracted PDF document to chunk
     * @return immutable list of document chunks ordered by page and position
     */
    public List<DocumentChunk> chunk(ExtractedPdfDocument document) {
        if (document == null) {
            throw new IllegalArgumentException("Extracted PDF document must not be null");
        }

        List<DocumentChunk> chunks = new ArrayList<>();
        int step = chunkSize - chunkOverlap;
        int chunkIndex = 0;

        for (ExtractedPdfPage page : document.pages()) {
            if (page == null || page.text() == null || page.text().isBlank()) {
                continue;
            }

            String pageText = page.text().strip();
            int length = pageText.length();
            int start = 0;

            while (start < length) {
                int end = Math.min(start + chunkSize, length);
                String content = pageText.substring(start, end);

                if (!content.isBlank()) {
                    chunks.add(new DocumentChunk(chunkIndex++, page.pageNumber(), content));
                }

                if (end == length) {
                    break;
                }
                start += step;
            }
        }

        return List.copyOf(chunks);
    }

    public int getChunkSize() {
        return chunkSize;
    }

    public int getChunkOverlap() {
        return chunkOverlap;
    }
}
