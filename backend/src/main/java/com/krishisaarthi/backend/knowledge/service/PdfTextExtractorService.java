package com.krishisaarthi.backend.knowledge.service;

import com.krishisaarthi.backend.knowledge.dto.ExtractedPdfDocument;
import com.krishisaarthi.backend.knowledge.dto.ExtractedPdfPage;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Extracts text page by page from PDF byte arrays using Apache PDFBox 3.
 */
@Service
public class PdfTextExtractorService {

    private static final String PAGE_SEPARATOR = "\n\n";

    /**
     * Extracts page-level and combined text from the given PDF content.
     *
     * @param pdfBytes raw PDF bytes
     * @param fileName original PDF file name
     * @return immutable document containing per-page and combined extracted text
     */
    public ExtractedPdfDocument extract(byte[] pdfBytes, String fileName) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new IllegalArgumentException("PDF content must not be null or empty");
        }
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("PDF file name must not be null or blank");
        }

        String normalizedFileName = fileName.strip();

        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            if (document.isEncrypted()) {
                throw new IllegalArgumentException(
                        "Encrypted PDF documents are not supported: " + normalizedFileName
                );
            }

            int totalPages = document.getNumberOfPages();
            if (totalPages == 0) {
                throw new IllegalArgumentException(
                        "PDF document contains no pages: " + normalizedFileName
                );
            }

            PDFTextStripper textStripper = new PDFTextStripper();
            textStripper.setSortByPosition(true);

            List<ExtractedPdfPage> pages = new ArrayList<>(totalPages);
            for (int pageNumber = 1; pageNumber <= totalPages; pageNumber++) {
                textStripper.setStartPage(pageNumber);
                textStripper.setEndPage(pageNumber);
                String pageText = normalizeText(textStripper.getText(document));
                pages.add(new ExtractedPdfPage(pageNumber, pageText));
            }

            String fullText = pages.stream()
                    .map(ExtractedPdfPage::text)
                    .filter(text -> !text.isBlank())
                    .collect(Collectors.joining(PAGE_SEPARATOR));

            if (fullText.isBlank()) {
                throw new IllegalArgumentException(
                        "PDF document contains no extractable text: " + normalizedFileName
                );
            }

            return new ExtractedPdfDocument(normalizedFileName, totalPages, pages, fullText);
        } catch (InvalidPasswordException exception) {
            throw new IllegalArgumentException(
                    "Encrypted PDF document requires a password: " + normalizedFileName,
                    exception
            );
        } catch (IOException exception) {
            throw new IllegalArgumentException(
                    "Failed to read invalid or corrupted PDF document: " + normalizedFileName,
                    exception
            );
        }
    }

    private String normalizeText(String rawText) {
        if (rawText == null) {
            return "";
        }
        return rawText.replace("\r\n", "\n")
                .replace('\r', '\n')
                .strip();
    }
}
