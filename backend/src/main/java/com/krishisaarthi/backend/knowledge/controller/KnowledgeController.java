package com.krishisaarthi.backend.knowledge.controller;

import com.krishisaarthi.backend.common.api.ApiResponse;
import com.krishisaarthi.backend.common.exception.ApiErrorResponse;
import com.krishisaarthi.backend.knowledge.dto.DocumentSummaryDto;
import com.krishisaarthi.backend.knowledge.dto.IngestDocumentMetadata;
import com.krishisaarthi.backend.knowledge.dto.IngestDocumentResponse;
import com.krishisaarthi.backend.knowledge.service.KnowledgeDocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/knowledge/documents")
@Tag(name = "Knowledge Documents", description = "Verified agricultural document ingestion and registry endpoints")
public class KnowledgeController {

    private final KnowledgeDocumentService knowledgeDocumentService;

    public KnowledgeController(KnowledgeDocumentService knowledgeDocumentService) {
        this.knowledgeDocumentService = knowledgeDocumentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Ingest a verified official PDF document",
            description = "Validates, extracts, chunks, embeds, and indexes a PDF from ICAR, IMD, PM-KISAN, or PMFBY into the in-memory vector store."
    )
    public ResponseEntity<ApiResponse<IngestDocumentResponse>> ingestDocument(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String documentId,
            @RequestParam String title,
            @RequestParam String sourceName,
            @RequestParam(required = false) String officialSourceUrl,
            @RequestParam String category,
            @RequestParam String language,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate publicationDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate lastVerifiedDate,
            @RequestParam String documentVersion,
            @RequestParam(defaultValue = "true") boolean active
    ) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded PDF file must not be empty");
        }
        if (file.getSize() > KnowledgeDocumentService.MAX_PDF_SIZE_BYTES) {
            throw new MaxUploadSizeExceededException(KnowledgeDocumentService.MAX_PDF_SIZE_BYTES);
        }

        byte[] pdfBytes;
        try {
            pdfBytes = file.getBytes();
        } catch (IOException exception) {
            throw new IllegalArgumentException("Failed to read uploaded PDF file", exception);
        }

        IngestDocumentMetadata metadata = new IngestDocumentMetadata(
                documentId,
                title,
                sourceName,
                officialSourceUrl,
                category,
                language,
                publicationDate,
                lastVerifiedDate,
                documentVersion,
                active
        );

        IngestDocumentResponse response = knowledgeDocumentService.ingestPdf(
                pdfBytes,
                file.getOriginalFilename(),
                file.getContentType(),
                metadata
        );

        HttpStatus status = response.deduplicated() ? HttpStatus.OK : HttpStatus.CREATED;
        String message = response.deduplicated()
                ? "Document was already indexed; skipped duplicate embedding"
                : "Document ingested and indexed successfully";
        return ResponseEntity.status(status).body(ApiResponse.success(message, response));
    }

    @GetMapping
    @Operation(summary = "List registered knowledge documents")
    public ApiResponse<List<DocumentSummaryDto>> listDocuments(
            @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        List<DocumentSummaryDto> documents = knowledgeDocumentService.listDocuments(activeOnly);
        return ApiResponse.success("Documents retrieved successfully", documents);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get knowledge document metadata by ID")
    public ApiResponse<DocumentSummaryDto> getDocument(@PathVariable("id") String id) {
        DocumentSummaryDto document = knowledgeDocumentService.getDocument(id);
        return ApiResponse.success("Document retrieved successfully", document);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidInput(
            IllegalArgumentException exception,
            HttpServletRequest request
    ) {
        return buildError(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler({
            MissingServletRequestPartException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ApiErrorResponse> handleMissingOrInvalidParameter(
            Exception exception,
            HttpServletRequest request
    ) {
        return buildError(
                HttpStatus.BAD_REQUEST,
                "Required file or metadata parameter is missing or invalid",
                request
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException exception,
            HttpServletRequest request
    ) {
        return buildError(
                HttpStatus.CONTENT_TOO_LARGE,
                "Uploaded PDF file exceeds maximum allowed size of 20 MB",
                request
        );
    }

    private ResponseEntity<ApiErrorResponse> buildError(
            HttpStatus status,
            String message,
            HttpServletRequest request
    ) {
        ApiErrorResponse error = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                Map.of()
        );
        return ResponseEntity.status(status).body(error);
    }
}
