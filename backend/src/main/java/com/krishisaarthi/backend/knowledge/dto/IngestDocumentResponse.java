package com.krishisaarthi.backend.knowledge.dto;

/**
 * Response payload returned after ingesting (or deduplicating) a PDF knowledge document.
 *
 * @param document summary metadata for the registered document
 * @param deduplicated {@code true} if an identical active document was already indexed and skipped
 * @param chunksIndexed number of newly embedded and indexed chunks ({@code 0} when deduplicated)
 */
public record IngestDocumentResponse(
        DocumentSummaryDto document,
        boolean deduplicated,
        int chunksIndexed
) {
}
