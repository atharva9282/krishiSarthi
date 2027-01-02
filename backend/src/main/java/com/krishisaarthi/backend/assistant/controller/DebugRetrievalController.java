package com.krishisaarthi.backend.assistant.controller;

import com.krishisaarthi.backend.assistant.dto.DebugRetrievalRequest;
import com.krishisaarthi.backend.assistant.dto.DebugRetrievalResponse;
import com.krishisaarthi.backend.assistant.dto.DebugRetrievedChunkDto;
import com.krishisaarthi.backend.assistant.service.RagRetrievalService;
import com.krishisaarthi.backend.assistant.service.RetrievalResult;
import com.krishisaarthi.backend.common.api.ApiResponse;
import com.krishisaarthi.backend.common.exception.ApiErrorResponse;
import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Development-only endpoint to inspect raw semantic retrieval rankings and similarity scores
 * without invoking LLM answer generation. Disabled unless
 * {@code krishisaarthi.debug.retrieval.enabled=true} is explicitly configured.
 */
@RestController
@RequestMapping("/api/v1/debug")
@ConditionalOnProperty(
        name = "krishisaarthi.debug.retrieval.enabled",
        havingValue = "true",
        matchIfMissing = false
)
@Tag(name = "Debug Retrieval", description = "Development-only semantic retrieval inspection endpoints")
public class DebugRetrievalController {

    private static final double UNFILTERED_MIN_SIMILARITY = -1.0;

    private final RagRetrievalService retrievalService;

    public DebugRetrievalController(RagRetrievalService retrievalService) {
        this.retrievalService = retrievalService;
    }

    @PostMapping("/retrieval")
    @Operation(
            summary = "Inspect top-K retrieved chunks and similarity scores (dev only)",
            description = "Reuses RagRetrievalService without calling Gemini chat generation. "
                    + "Defaults to unfiltered ranking (minSimilarity=-1.0) so chunks below the configured threshold can be inspected."
    )
    public ApiResponse<DebugRetrievalResponse> inspectRetrieval(
            @Valid @RequestBody DebugRetrievalRequest request
    ) {
        int effectiveTopK = request.topK() != null ? request.topK() : retrievalService.getTopK();
        double configuredThreshold = retrievalService.getMinSimilarityThreshold();
        double appliedThreshold;
        if (request.minSimilarity() != null) {
            appliedThreshold = request.minSimilarity();
        } else if (Boolean.TRUE.equals(request.applyThreshold())) {
            appliedThreshold = configuredThreshold;
        } else {
            appliedThreshold = UNFILTERED_MIN_SIMILARITY;
        }

        long startNanos = System.nanoTime();
        RetrievalResult result = retrievalService.retrieve(
                request.query().strip(),
                effectiveTopK,
                appliedThreshold
        );
        long latencyMs = (System.nanoTime() - startNanos) / 1_000_000L;

        List<RetrievedChunk> chunks = result.validChunks();
        List<DebugRetrievedChunkDto> items = new ArrayList<>(chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            RetrievedChunk retrieved = chunks.get(i);
            VectorChunkRecord record = retrieved.chunk();
            DocumentMetadata metadata = record.metadata();
            double score = retrieved.similarityScore();
            items.add(new DebugRetrievedChunkDto(
                    i + 1,
                    record.chunkId(),
                    metadata.documentId(),
                    metadata.title(),
                    metadata.sourceName(),
                    metadata.officialSourceUrl(),
                    metadata.documentVersion(),
                    record.pageNumber(),
                    record.section(),
                    metadata.lastVerifiedDate(),
                    metadata.active(),
                    score,
                    score >= configuredThreshold,
                    record.content()
            ));
        }

        DebugRetrievalResponse payload = new DebugRetrievalResponse(
                request.query().strip(),
                effectiveTopK,
                configuredThreshold,
                appliedThreshold,
                result.rawMatchCount(),
                result.filteredOutCount(),
                result.knowledgeBaseEmpty(),
                items.size(),
                latencyMs,
                List.copyOf(items)
        );
        return ApiResponse.success("Retrieval inspection completed", payload);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidRequest(
            IllegalArgumentException exception,
            HttpServletRequest request
    ) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        ApiErrorResponse error = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                exception.getMessage(),
                request.getRequestURI(),
                Map.of()
        );
        return ResponseEntity.status(status).body(error);
    }
}
