package com.krishisaarthi.backend.knowledge.service;

import com.krishisaarthi.backend.common.exception.ResourceNotFoundException;
import com.krishisaarthi.backend.knowledge.dto.DocumentChunk;
import com.krishisaarthi.backend.knowledge.dto.DocumentSummaryDto;
import com.krishisaarthi.backend.knowledge.dto.EmbeddedChunk;
import com.krishisaarthi.backend.knowledge.dto.IngestDocumentMetadata;
import com.krishisaarthi.backend.knowledge.dto.IngestDocumentResponse;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import com.krishisaarthi.backend.knowledge.model.KnowledgeSource;
import com.krishisaarthi.backend.knowledge.model.Language;
import com.krishisaarthi.backend.knowledge.repository.DocumentMetadataRepository;
import com.krishisaarthi.backend.knowledge.storage.VectorStoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Coordinates validated PDF upload ingestion, deduplication, embedding generation,
 * document metadata registration, and vector store indexing.
 */
@Service
public class KnowledgeDocumentService {

    public static final long MAX_PDF_SIZE_BYTES = 20L * 1024L * 1024L;
    private static final byte[] PDF_MAGIC_BYTES = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final DocumentIngestionService documentIngestionService;
    private final EmbeddingService embeddingService;
    private final DocumentMetadataRepository metadataRepository;
    private final VectorStoreRepository vectorStoreRepository;
    private final TransactionTemplate transactionTemplate;

    public KnowledgeDocumentService(
            DocumentIngestionService documentIngestionService,
            EmbeddingService embeddingService,
            DocumentMetadataRepository metadataRepository,
            VectorStoreRepository vectorStoreRepository
    ) {
        this(documentIngestionService, embeddingService, metadataRepository, vectorStoreRepository, null);
    }

    @Autowired
    public KnowledgeDocumentService(
            DocumentIngestionService documentIngestionService,
            EmbeddingService embeddingService,
            DocumentMetadataRepository metadataRepository,
            VectorStoreRepository vectorStoreRepository,
            @Autowired(required = false) TransactionTemplate transactionTemplate
    ) {
        this.documentIngestionService = documentIngestionService;
        this.embeddingService = embeddingService;
        this.metadataRepository = metadataRepository;
        this.vectorStoreRepository = vectorStoreRepository;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Validates, extracts, chunks, embeds, and indexes an official PDF document.
     *
     * <p>Re-uploading an identical active document (matching SHA-256 checksum) without an explicit
     * {@code documentId} skips duplicate indexing and returns the existing metadata. Providing an
     * existing {@code documentId} replaces its indexed chunks atomically.
     */
    public IngestDocumentResponse ingestPdf(
            byte[] pdfBytes,
            String fileName,
            String contentType,
            IngestDocumentMetadata requestMetadata
    ) {
        validatePdfUpload(pdfBytes, fileName, contentType);
        if (requestMetadata == null) {
            throw new IllegalArgumentException("Document metadata must not be null");
        }

        KnowledgeSource source = KnowledgeSource.fromValue(requestMetadata.sourceName());
        Language language = Language.fromCodeOrName(requestMetadata.language());
        String checksum = computeSha256Hex(pdfBytes);

        LocalDate today = LocalDate.now();
        if (requestMetadata.lastVerifiedDate() != null && requestMetadata.lastVerifiedDate().isAfter(today)) {
            throw new IllegalArgumentException("Last verified date cannot be in the future");
        }

        String requestedDocumentId = normalizeOptionalId(requestMetadata.documentId());
        if (requestedDocumentId == null && requestMetadata.active()) {
            Optional<DocumentMetadata> existing = metadataRepository.findActiveByChecksum(checksum);
            if (existing.isPresent() && vectorStoreRepository.countByDocumentId(existing.get().documentId()) > 0) {
                return new IngestDocumentResponse(
                        DocumentSummaryDto.fromMetadata(existing.get()),
                        true,
                        0
                );
            }
        }

        String documentId = requestedDocumentId != null ? requestedDocumentId : UUID.randomUUID().toString();
        Instant now = Instant.now();

        DocumentMetadata metadata = new DocumentMetadata(
                documentId,
                requestMetadata.title(),
                source,
                requestMetadata.officialSourceUrl(),
                requestMetadata.category(),
                language,
                requestMetadata.publicationDate(),
                requestMetadata.lastVerifiedDate(),
                requestMetadata.documentVersion(),
                requestMetadata.active(),
                checksum,
                0,
                now
        );

        List<DocumentChunk> chunks = documentIngestionService.ingest(pdfBytes, fileName);
        List<EmbeddedChunk> embeddedChunks = embeddingService.embedAll(chunks);

        DocumentMetadata finalMetadata = metadata.withChunkCountAndIndexedAt(embeddedChunks.size(), now);
        List<VectorChunkRecord> vectorRecords = new ArrayList<>(embeddedChunks.size());
        for (EmbeddedChunk embedded : embeddedChunks) {
            DocumentChunk chunk = embedded.chunk();
            String chunkId = documentId + ":" + chunk.chunkIndex();
            vectorRecords.add(new VectorChunkRecord(
                    chunkId,
                    finalMetadata,
                    chunk.chunkIndex(),
                    chunk.pageNumber(),
                    null,
                    chunk.content(),
                    embedded.embedding()
            ));
        }

        Runnable persistAction = () -> {
            metadataRepository.saveWithContent(finalMetadata, fileName.strip(), pdfBytes);
            vectorStoreRepository.upsertDocumentChunks(documentId, vectorRecords);
        };
        if (transactionTemplate != null) {
            transactionTemplate.executeWithoutResult(status -> persistAction.run());
        } else {
            persistAction.run();
        }

        return new IngestDocumentResponse(
                DocumentSummaryDto.fromMetadata(finalMetadata),
                false,
                vectorRecords.size()
        );
    }

    public List<DocumentSummaryDto> listDocuments(boolean activeOnly) {
        List<DocumentMetadata> documents = activeOnly
                ? metadataRepository.findAllActive()
                : metadataRepository.findAll();
        return documents.stream()
                .map(DocumentSummaryDto::fromMetadata)
                .toList();
    }

    public DocumentSummaryDto getDocument(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException("Document ID must not be blank");
        }
        DocumentMetadata metadata = metadataRepository.findById(documentId.strip())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Knowledge document not found with ID: " + documentId.strip()
                ));
        return DocumentSummaryDto.fromMetadata(metadata);
    }

    public void deleteDocument(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException("Document ID must not be blank");
        }
        String normalizedId = documentId.strip();
        boolean existed = metadataRepository.deleteById(normalizedId);
        int removedChunks = vectorStoreRepository.deleteByDocumentId(normalizedId);
        if (!existed && removedChunks == 0) {
            throw new ResourceNotFoundException("Knowledge document not found with ID: " + normalizedId);
        }
    }

    private void validatePdfUpload(byte[] pdfBytes, String fileName, String contentType) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded PDF file must not be empty");
        }
        if (pdfBytes.length > MAX_PDF_SIZE_BYTES) {
            throw new IllegalArgumentException("Uploaded PDF file exceeds maximum allowed size of 20 MB");
        }
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Uploaded file name must not be blank");
        }
        if (!fileName.strip().toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF files (.pdf) are supported");
        }
        if (contentType != null && !contentType.isBlank()) {
            String normalizedType = contentType.strip().toLowerCase();
            if (!normalizedType.equals("application/pdf")
                    && !normalizedType.equals("application/octet-stream")) {
                throw new IllegalArgumentException("Unsupported file content type: " + contentType.strip());
            }
        }
        if (!hasPdfMagicBytes(pdfBytes)) {
            throw new IllegalArgumentException("Uploaded file is not a valid PDF document");
        }
    }

    private boolean hasPdfMagicBytes(byte[] bytes) {
        if (bytes.length < PDF_MAGIC_BYTES.length) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC_BYTES.length; i++) {
            if (bytes[i] != PDF_MAGIC_BYTES[i]) {
                return false;
            }
        }
        return true;
    }

    private String normalizeOptionalId(String documentId) {
        return (documentId == null || documentId.isBlank()) ? null : documentId.strip();
    }

    private String computeSha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is not available", exception);
        }
    }
}
