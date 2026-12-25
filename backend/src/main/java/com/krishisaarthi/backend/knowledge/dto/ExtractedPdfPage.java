package com.krishisaarthi.backend.knowledge.dto;

/**
 * Immutable representation of text extracted from a single PDF page.
 *
 * @param pageNumber 1-based page number within the PDF document
 * @param text extracted text content of the page
 */
public record ExtractedPdfPage(
        int pageNumber,
        String text
) {
}
