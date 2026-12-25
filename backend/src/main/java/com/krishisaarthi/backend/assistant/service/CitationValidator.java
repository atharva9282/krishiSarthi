package com.krishisaarthi.backend.assistant.service;

import com.krishisaarthi.backend.assistant.dto.CitationDto;
import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Deterministically validates LLM-referenced evidence IDs and constructs citations strictly
 * from backend-verified retrieved document metadata.
 */
@Service
public class CitationValidator {

    private static final String EVIDENCE_PREFIX = "EVIDENCE_";

    /**
     * Maps retrieved chunks to stable prompt evidence IDs ({@code EVIDENCE_1}, {@code EVIDENCE_2}, ...).
     */
    public Map<String, RetrievedChunk> indexEvidence(List<RetrievedChunk> retrievedChunks) {
        Map<String, RetrievedChunk> evidenceMap = new LinkedHashMap<>();
        if (retrievedChunks == null) {
            return evidenceMap;
        }
        for (int i = 0; i < retrievedChunks.size(); i++) {
            evidenceMap.put(EVIDENCE_PREFIX + (i + 1), retrievedChunks.get(i));
        }
        return evidenceMap;
    }

    /**
     * Resolves and deduplicates citations strictly against retrieved chunks and eligible metadata.
     * Any fabricated, unknown, blank, inactive, or incomplete citation IDs are discarded.
     */
    public List<CitationDto> validateCitations(
            List<String> citedEvidenceIds,
            Map<String, RetrievedChunk> evidenceMap,
            LocalDate referenceDate
    ) {
        if (citedEvidenceIds == null || citedEvidenceIds.isEmpty()
                || evidenceMap == null || evidenceMap.isEmpty()) {
            return List.of();
        }

        List<CitationDto> validated = new ArrayList<>();
        Set<String> dedupeKeys = new LinkedHashSet<>();

        for (String rawId : citedEvidenceIds) {
            if (rawId == null || rawId.isBlank()) {
                continue;
            }
            String normalizedId = rawId.strip().replace("[", "").replace("]", "");
            RetrievedChunk retrieved = evidenceMap.get(normalizedId);
            if (retrieved == null) {
                continue;
            }

            VectorChunkRecord record = retrieved.chunk();
            DocumentMetadata metadata = record.metadata();
            if (!metadata.isEligibleForCitation(referenceDate)) {
                continue;
            }

            String dedupeKey = metadata.documentId() + "|" + record.pageNumber()
                    + "|" + (record.section() == null ? "" : record.section());
            if (!dedupeKeys.add(dedupeKey)) {
                continue;
            }

            validated.add(new CitationDto(
                    metadata.documentId(),
                    metadata.title(),
                    metadata.sourceName(),
                    metadata.officialSourceUrl(),
                    record.pageNumber(),
                    record.section(),
                    metadata.lastVerifiedDate()
            ));
        }

        return List.copyOf(validated);
    }
}
