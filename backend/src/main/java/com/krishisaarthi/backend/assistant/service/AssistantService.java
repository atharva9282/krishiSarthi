package com.krishisaarthi.backend.assistant.service;

import com.krishisaarthi.backend.assistant.dto.ChatRequest;
import com.krishisaarthi.backend.assistant.dto.ChatResponse;
import com.krishisaarthi.backend.assistant.dto.CitationDto;
import com.krishisaarthi.backend.assistant.dto.RagModelOutput;
import com.krishisaarthi.backend.assistant.dto.RetrievalInfoDto;
import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import com.krishisaarthi.backend.knowledge.model.Language;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Orchestrates the end-to-end multilingual agricultural RAG pipeline:
 * language resolution -> retrieval -> grounded generation -> citation validation -> escalation.
 */
@Service
public class AssistantService {

    private final ChatClient chatClient;
    private final LanguageDetectionService languageDetectionService;
    private final RagRetrievalService retrievalService;
    private final UncertaintyEvaluator uncertaintyEvaluator;
    private final CitationValidator citationValidator;

    public AssistantService(
            ChatClient.Builder chatClientBuilder,
            LanguageDetectionService languageDetectionService,
            RagRetrievalService retrievalService,
            UncertaintyEvaluator uncertaintyEvaluator,
            CitationValidator citationValidator
    ) {
        this.chatClient = chatClientBuilder.build();
        this.languageDetectionService = languageDetectionService;
        this.retrievalService = retrievalService;
        this.uncertaintyEvaluator = uncertaintyEvaluator;
        this.citationValidator = citationValidator;
    }

    /**
     * Convenience wrapper preserved for callers passing only a raw question string.
     */
    public String askGemini(String question) {
        return chat(new ChatRequest(question)).answer();
    }

    /**
     * Answers a farmer's question using only verified retrieved document chunks and
     * backend-validated citations.
     */
    public ChatResponse chat(ChatRequest request) {
        if (request == null || request.question() == null || request.question().isBlank()) {
            throw new IllegalArgumentException("Question must not be null or blank");
        }

        String question = request.question().strip();
        Language language = languageDetectionService.resolveLanguage(question, request.language());
        boolean caseSpecificEscalation = uncertaintyEvaluator.requiresCaseSpecificEscalation(question);
        boolean ambiguous = uncertaintyEvaluator.needsClarification(question);

        RetrievalResult retrieval = retrievalService.retrieve(question);
        if (retrieval.validChunks().isEmpty()) {
            String status = determineEmptyStatus(retrieval);
            boolean escalate = true;
            RetrievalInfoDto info = new RetrievalInfoDto(
                    0,
                    retrieval.filteredOutCount(),
                    0.0,
                    retrieval.similarityThreshold(),
                    false,
                    status
            );
            String answer = uncertaintyEvaluator.noEvidenceMessage(language, ambiguous, escalate);
            return new ChatResponse(answer, language.code(), List.of(), ambiguous, escalate, info);
        }

        Map<String, RetrievedChunk> evidenceMap = citationValidator.indexEvidence(retrieval.validChunks());
        String systemPrompt = buildSystemPrompt(language);
        String userPrompt = buildUserPrompt(question, evidenceMap);

        RagModelOutput modelOutput = chatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .call()
                .entity(RagModelOutput.class);

        if (modelOutput == null || modelOutput.answer() == null || modelOutput.answer().isBlank()) {
            RetrievalInfoDto info = new RetrievalInfoDto(
                    retrieval.validChunks().size(),
                    retrieval.filteredOutCount(),
                    retrieval.topSimilarityScore(),
                    retrieval.similarityThreshold(),
                    false,
                    "INSUFFICIENT_EVIDENCE"
            );
            return new ChatResponse(
                    uncertaintyEvaluator.insufficientEvidenceMessage(language),
                    language.code(),
                    List.of(),
                    ambiguous,
                    true,
                    info
            );
        }

        List<CitationDto> validatedCitations = citationValidator.validateCitations(
                modelOutput.citedEvidenceIds(),
                evidenceMap,
                LocalDate.now()
        );

        boolean hasValidCitations = !validatedCitations.isEmpty();
        boolean grounded = modelOutput.sufficientEvidence() && hasValidCitations;
        boolean needsClarification = ambiguous || modelOutput.needsClarification();
        boolean needsEscalation = caseSpecificEscalation || modelOutput.needsEscalation() || !grounded;

        String finalAnswer = modelOutput.answer().strip();
        String status;
        if (!modelOutput.sufficientEvidence()) {
            status = "INSUFFICIENT_EVIDENCE";
            if (!hasValidCitations) {
                finalAnswer = uncertaintyEvaluator.insufficientEvidenceMessage(language);
            }
        } else if (!hasValidCitations) {
            status = "NO_VALID_CITATIONS";
            finalAnswer = uncertaintyEvaluator.insufficientEvidenceMessage(language);
        } else if (needsEscalation) {
            status = "ESCALATION_REQUIRED";
        } else if (needsClarification) {
            status = "CLARIFICATION_NEEDED";
        } else {
            status = "GROUNDED";
        }

        if (needsEscalation) {
            finalAnswer = appendEscalationNote(finalAnswer, language);
        }

        RetrievalInfoDto info = new RetrievalInfoDto(
                retrieval.validChunks().size(),
                retrieval.filteredOutCount(),
                retrieval.topSimilarityScore(),
                retrieval.similarityThreshold(),
                grounded,
                status
        );

        return new ChatResponse(
                finalAnswer,
                language.code(),
                validatedCitations,
                needsClarification,
                needsEscalation,
                info
        );
    }

    private String determineEmptyStatus(RetrievalResult retrieval) {
        if (retrieval.knowledgeBaseEmpty()) {
            return "EMPTY_KNOWLEDGE_BASE";
        }
        if (retrieval.rawMatchCount() > 0 && retrieval.filteredOutCount() == retrieval.rawMatchCount()) {
            return "INVALID_OR_INACTIVE_SOURCES";
        }
        return "BELOW_THRESHOLD";
    }

    private String appendEscalationNote(String answer, Language language) {
        String note = uncertaintyEvaluator.escalationSuffix(language);
        if (answer.contains("KVK") || answer.contains(note)) {
            return answer;
        }
        return answer + "\n\n" + note;
    }

    private String buildSystemPrompt(Language language) {
        return """
                You are KrishiSaarthi, a factual agricultural assistant for Indian farmers.
                Rules you MUST follow:
                1. Respond strictly in %s (use Devanagari script for Hindi and Marathi).
                2. Use ONLY the provided [EVIDENCE_n] excerpts as your factual basis.
                3. Never invent schemes, subsidy amounts, eligibility rules, deadlines, URLs, or pesticide dosages.
                4. Never write your own document titles, page numbers, or URLs as citations.
                   Instead, list ONLY the exact evidence IDs (e.g. "EVIDENCE_1") you relied on in citedEvidenceIds.
                5. If the evidence does not sufficiently answer the question, set sufficientEvidence=false
                   and clearly explain what verified information is unavailable.
                6. If important context (crop, location, scheme, or symptom) is missing, set needsClarification=true
                   and ask a short clarifying question.
                7. If the question requires case-specific decisions (bank/account status, rejected claims,
                   exact field diagnosis, legal or emergency issues), set needsEscalation=true and advise
                   contacting a local agricultural officer or Krishi Vigyan Kendra (KVK).
                8. Keep answers clear, concise, practical, and farmer-friendly.
                """.formatted(language.displayName());
    }

    private String buildUserPrompt(String question, Map<String, RetrievedChunk> evidenceMap) {
        StringBuilder builder = new StringBuilder();
        builder.append("VERIFIED EVIDENCE:\n\n");

        for (Map.Entry<String, RetrievedChunk> entry : evidenceMap.entrySet()) {
            VectorChunkRecord record = entry.getValue().chunk();
            DocumentMetadata metadata = record.metadata();
            builder.append("[").append(entry.getKey()).append("]\n")
                    .append("Source: ").append(metadata.sourceName()).append("\n")
                    .append("Title: ").append(metadata.title()).append("\n")
                    .append("Page: ").append(record.pageNumber()).append("\n");
            if (record.section() != null) {
                builder.append("Section: ").append(record.section()).append("\n");
            }
            builder.append("Last Verified: ").append(metadata.lastVerifiedDate()).append("\n")
                    .append("Content:\n").append(record.content()).append("\n\n");
        }

        builder.append("FARMER QUESTION:\n").append(question);
        return builder.toString();
    }
}
