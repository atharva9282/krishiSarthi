package com.krishisaarthi.backend.knowledge.dto;

/**
 * Immutable representation of a single text chunk derived from an extracted PDF page.
 *
 * @param chunkIndex 0-based sequential index of the chunk within the document
 * @param pageNumber 1-based original PDF page number from which the chunk was created
 * @param content extracted text content for this chunk
 */
public record DocumentChunk(
        int chunkIndex,
        int pageNumber,
        String content
) {
}
