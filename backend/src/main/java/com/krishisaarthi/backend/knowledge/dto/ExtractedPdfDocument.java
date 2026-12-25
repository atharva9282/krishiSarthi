package com.krishisaarthi.backend.knowledge.dto;

import java.util.List;

/**
 * Immutable representation of text extracted from a PDF document.
 *
 * @param fileName original PDF file name
 * @param totalPages total number of pages in the PDF document
 * @param pages ordered list of extracted pages
 * @param fullText combined text content across all pages
 */
public record ExtractedPdfDocument(
        String fileName,
        int totalPages,
        List<ExtractedPdfPage> pages,
        String fullText
) {
    public ExtractedPdfDocument {
        pages = pages == null ? List.of() : List.copyOf(pages);
    }
}
