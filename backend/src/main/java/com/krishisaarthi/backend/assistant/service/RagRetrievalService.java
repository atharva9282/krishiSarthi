package com.krishisaarthi.backend.assistant.service;

import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.dto.VectorSearchQuery;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import com.krishisaarthi.backend.knowledge.repository.DocumentMetadataRepository;
import com.krishisaarthi.backend.knowledge.service.EmbeddingService;
import com.krishisaarthi.backend.knowledge.storage.VectorStoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Retrieves top-K relevant, active, citation-eligible chunks using cosine similarity.
 */
@Service
public class RagRetrievalService {

    private final EmbeddingService embeddingService;
    private final VectorStoreRepository vectorStoreRepository;
    private final DocumentMetadataRepository metadataRepository;
    private final int topK;
    private final double minSimilarityThreshold;

    @Autowired
    public RagRetrievalService(
            EmbeddingService embeddingService,
            VectorStoreRepository vectorStoreRepository,
            DocumentMetadataRepository metadataRepository,
            @Value("${krishisaarthi.rag.top-k:5}") int topK,
            @Value("${krishisaarthi.rag.similarity-threshold:0.65}") double minSimilarityThreshold
    ) {
        if (topK <= 0) {
            throw new IllegalArgumentException("RAG top-K must be positive");
        }
        if (!Double.isFinite(minSimilarityThreshold)
                || minSimilarityThreshold < -1.0
                || minSimilarityThreshold > 1.0) {
            throw new IllegalArgumentException("RAG similarity threshold must be within [-1.0, 1.0]");
        }
        this.embeddingService = embeddingService;
        this.vectorStoreRepository = vectorStoreRepository;
        this.metadataRepository = metadataRepository;
        this.topK = topK;
        this.minSimilarityThreshold = minSimilarityThreshold;
    }

    public RetrievalResult retrieve(String question) {
        return retrieve(question, topK, minSimilarityThreshold);
    }

    /**
     * Retrieves top-{@code requestedTopK} active, citation-eligible chunks meeting
     * {@code requestedMinSimilarity} using cosine similarity. Allows debug inspection
     * tooling to request unfiltered rankings (e.g. {@code -1.0}) without duplicating logic.
     */
    public RetrievalResult retrieve(String question, int requestedTopK, double requestedMinSimilarity) {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("Question must not be null or blank");
        }
        if (requestedTopK <= 0) {
            throw new IllegalArgumentException("RAG top-K must be positive");
        }
        if (!Double.isFinite(requestedMinSimilarity)
                || requestedMinSimilarity < -1.0
                || requestedMinSimilarity > 1.0) {
            throw new IllegalArgumentException("RAG similarity threshold must be within [-1.0, 1.0]");
        }

        if (vectorStoreRepository.countAll() == 0) {
            return new RetrievalResult(List.of(), 0, 0, 0.0, requestedMinSimilarity, true);
        }

        float[] queryEmbedding = embeddingService.embedQuery(question);
        VectorSearchQuery query = new VectorSearchQuery(
                queryEmbedding, requestedTopK, requestedMinSimilarity, true, null, null
        );
        List<RetrievedChunk> candidates = vectorStoreRepository.similaritySearch(query);

        LocalDate today = LocalDate.now();
        List<RetrievedChunk> valid = new ArrayList<>();
        int filteredOut = 0;

        for (RetrievedChunk candidate : candidates) {
            Optional<DocumentMetadata> latestMetadata =
                    metadataRepository.findById(candidate.chunk().metadata().documentId());
            if (latestMetadata.isEmpty()) {
                filteredOut++;
                continue;
            }
            DocumentMetadata effectiveMetadata = latestMetadata.get();
            if (!effectiveMetadata.isEligibleForCitation(today)) {
                filteredOut++;
                continue;
            }
            valid.add(withLatestMetadata(candidate, effectiveMetadata));
        }

        double topScore = valid.isEmpty() ? 0.0 : valid.get(0).similarityScore();
        return new RetrievalResult(
                List.copyOf(valid),
                candidates.size(),
                filteredOut,
                topScore,
                requestedMinSimilarity,
                false
        );
    }

    private RetrievedChunk withLatestMetadata(RetrievedChunk candidate, DocumentMetadata latestMetadata) {
        VectorChunkRecord original = candidate.chunk();
        if (original.metadata().equals(latestMetadata)) {
            return candidate;
        }
        VectorChunkRecord refreshed = new VectorChunkRecord(
                original.chunkId(),
                latestMetadata,
                original.chunkIndex(),
                original.pageNumber(),
                original.section(),
                original.content(),
                original.embedding()
        );
        return new RetrievedChunk(refreshed, candidate.similarityScore());
    }

    public int getTopK() {
        return topK;
    }

    public double getMinSimilarityThreshold() {
        return minSimilarityThreshold;
    }
}
