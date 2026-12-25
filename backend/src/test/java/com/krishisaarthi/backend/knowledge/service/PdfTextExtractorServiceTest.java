package com.krishisaarthi.backend.knowledge.service;

import com.krishisaarthi.backend.knowledge.dto.ExtractedPdfDocument;
import com.krishisaarthi.backend.knowledge.dto.ExtractedPdfPage;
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

class PdfTextExtractorServiceTest {

    private final PdfTextExtractorService extractorService = new PdfTextExtractorService();

    @Test
    void extractsTextFromValidTwoPagePdf() throws IOException {
        byte[] pdfBytes = createPdfWithPages(
                "PMFBY Kharif crop insurance premium is 2 percent.",
                "PM-KISAN provides Rs 6000 per year to eligible farmers."
        );

        ExtractedPdfDocument result = extractorService.extract(pdfBytes, "scheme-guide.pdf");

        assertEquals("scheme-guide.pdf", result.fileName());
        assertEquals(2, result.totalPages());
        assertEquals(2, result.pages().size());
        assertEquals("PMFBY Kharif crop insurance premium is 2 percent.", result.pages().get(0).text());
        assertEquals("PM-KISAN provides Rs 6000 per year to eligible farmers.", result.pages().get(1).text());
    }

    @Test
    void preservesOneBasedPageNumbers() throws IOException {
        byte[] pdfBytes = createPdfWithPages("First page content", "Second page content");

        ExtractedPdfDocument result = extractorService.extract(pdfBytes, "advisory.pdf");

        List<ExtractedPdfPage> pages = result.pages();
        assertEquals(1, pages.get(0).pageNumber());
        assertEquals(2, pages.get(1).pageNumber());
    }

    @Test
    void combinesPageTextWithPageBoundaries() throws IOException {
        String pageOne = "ICAR rice advisory for Kharif season.";
        String pageTwo = "IMD forecasts normal monsoon rainfall.";
        byte[] pdfBytes = createPdfWithPages(pageOne, pageTwo);

        ExtractedPdfDocument result = extractorService.extract(pdfBytes, "combined.pdf");

        assertEquals(pageOne + "\n\n" + pageTwo, result.fullText());
    }

    @Test
    void rejectsNullAndEmptyByteArrays() {
        IllegalArgumentException nullException = assertThrows(
                IllegalArgumentException.class,
                () -> extractorService.extract(null, "empty.pdf")
        );
        assertTrue(nullException.getMessage().contains("must not be null or empty"));

        IllegalArgumentException emptyException = assertThrows(
                IllegalArgumentException.class,
                () -> extractorService.extract(new byte[0], "empty.pdf")
        );
        assertTrue(emptyException.getMessage().contains("must not be null or empty"));
    }

    @Test
    void rejectsInvalidOrCorruptedPdfBytes() {
        byte[] corruptedBytes = "not a real pdf document".getBytes(StandardCharsets.UTF_8);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> extractorService.extract(corruptedBytes, "corrupt.pdf")
        );
        assertTrue(exception.getMessage().contains("invalid or corrupted PDF document"));
    }

    @Test
    void rejectsPdfWithNoExtractableText() throws IOException {
        byte[] blankPdfBytes = createBlankPdf();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> extractorService.extract(blankPdfBytes, "blank.pdf")
        );
        assertTrue(exception.getMessage().contains("no extractable text"));
    }

    private byte[] createPdfWithPages(String... pageTexts) throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            for (String text : pageTexts) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                    contentStream.beginText();
                    contentStream.setFont(font, 12);
                    contentStream.newLineAtOffset(50, 700);
                    contentStream.showText(text);
                    contentStream.endText();
                }
            }

            document.save(outputStream);
            return outputStream.toByteArray();
        }
    }

    private byte[] createBlankPdf() throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            document.addPage(new PDPage());
            document.save(outputStream);
            return outputStream.toByteArray();
        }
    }
}
