package com.krishisaarthi.backend.assistant.service;

import com.krishisaarthi.backend.assistant.dto.ChatRequest;
import com.krishisaarthi.backend.assistant.dto.ChatResponse;
import com.krishisaarthi.backend.assistant.dto.CitationDto;
import com.krishisaarthi.backend.assistant.dto.RagModelOutput;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import com.krishisaarthi.backend.knowledge.model.KnowledgeSource;
import com.krishisaarthi.backend.knowledge.model.Language;
import com.krishisaarthi.backend.knowledge.repository.InMemoryDocumentMetadataRepository;
import com.krishisaarthi.backend.knowledge.service.EmbeddingService;
import com.krishisaarthi.backend.knowledge.storage.InMemoryVectorStoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssistantServiceTest {

    @Mock
    private EmbeddingModel embeddingModel;

    @Mock
    private ChatClient.Builder chatClientBuilder;

    private ChatClient chatClient;
    private ChatClient.ChatClientRequestSpec requestSpec;
    private ChatClient.CallResponseSpec callResponseSpec;
    private InMemoryDocumentMetadataRepository metadataRepository;
    private InMemoryVectorStoreRepository vectorStoreRepository;
    private AssistantService assistantService;

    @BeforeEach
    void setUp() {
        chatClient = mock(ChatClient.class);
        requestSpec = mock(ChatClient.ChatClientRequestSpec.class, Answers.RETURNS_SELF);
        callResponseSpec = mock(ChatClient.CallResponseSpec.class);
        when(chatClientBuilder.build()).thenReturn(chatClient);

        metadataRepository = new InMemoryDocumentMetadataRepository();
        vectorStoreRepository = new InMemoryVectorStoreRepository();

        assistantService = new AssistantService(
                chatClientBuilder,
                new LanguageDetectionService(),
                new RagRetrievalService(
                        new EmbeddingService(embeddingModel),
                        vectorStoreRepository,
                        metadataRepository,
                        5,
                        0.65
                ),
                new UncertaintyEvaluator(),
                new CitationValidator()
        );
    }

    @Test
    void answersEnglishQuestionUsingRetrievedContextAndBackendCitations() {
        indexSampleDocument("pmfby-1", KnowledgeSource.PMFBY, true,
                "Kharif crop insurance premium is 2 percent.", new float[]{1f, 0f, 0f});
        indexSampleDocument("imd-1", KnowledgeSource.IMD, true,
                "Unrelated rainfall bullet.", new float[]{0f, 1f, 0f});
        when(embeddingModel.embed("What is the PMFBY Kharif premium?")).thenReturn(new float[]{0.98f, 0.05f, 0f});
        stubChatClient(new RagModelOutput(
                "For Kharif crops under PMFBY, the premium is 2%.",
                List.of("EVIDENCE_1"),
                true, false, false
        ));

        ChatResponse response = assistantService.chat(new ChatRequest("What is the PMFBY Kharif premium?"));

        ArgumentCaptor<String> userPromptCaptor = ArgumentCaptor.forClass(String.class);
        verify(requestSpec).user(userPromptCaptor.capture());
        String sentPrompt = userPromptCaptor.getValue();
        assertTrue(sentPrompt.contains("Kharif crop insurance premium is 2 percent."));
        assertFalse(sentPrompt.contains("Unrelated rainfall bullet."));

        assertEquals("en", response.language());
        assertTrue(response.retrievalInfo().grounded());
        assertEquals("GROUNDED", response.retrievalInfo().status());
        assertEquals(1, response.citations().size());
        CitationDto citation = response.citations().get(0);
        assertEquals("pmfby-1", citation.documentId());
        assertEquals("PMFBY", citation.sourceName());
        assertEquals("https://pmfby.gov.in/pmfby-1", citation.sourceUrl());
        assertEquals(3, citation.pageNumber());
        assertEquals(LocalDate.of(2025, 6, 15), citation.lastVerifiedDate());
    }

    @Test
    void supportsMarathiQuestionAgainstEnglishDocument() {
        indexSampleDocument("pmfby-en", KnowledgeSource.PMFBY, true,
                "PMFBY Kharif premium rate is 2 percent.", new float[]{1f, 0f, 0f});
        String marathiQuestion = "खरीप पिकासाठी पीएमएफबीवाय विमा हप्ता किती आहे?";
        when(embeddingModel.embed(marathiQuestion)).thenReturn(new float[]{0.95f, 0.1f, 0f});
        stubChatClient(new RagModelOutput(
                "पीएमएफबीवाय अंतर्गत खरीप पिकांसाठी विमा हप्ता २% आहे.",
                List.of("EVIDENCE_1"),
                true, false, false
        ));

        ChatResponse response = assistantService.chat(new ChatRequest(marathiQuestion));

        ArgumentCaptor<String> systemPromptCaptor = ArgumentCaptor.forClass(String.class);
        verify(requestSpec).system(systemPromptCaptor.capture());
        assertTrue(systemPromptCaptor.getValue().contains("Marathi"));

        assertEquals("mr", response.language());
        assertEquals(1, response.citations().size());
        assertEquals("pmfby-en", response.citations().get(0).documentId());
    }

    @Test
    void supportsHindiQuestionAgainstEnglishDocument() {
        indexSampleDocument("pmkisan-en", KnowledgeSource.PM_KISAN, true,
                "PM-KISAN provides Rs 6000 annual benefit in three installments.", new float[]{0f, 1f, 0f});
        String hindiQuestion = "पीएम किसान योजना में किसानों को सालाना कितनी राशि मिलती है?";
        when(embeddingModel.embed(hindiQuestion)).thenReturn(new float[]{0.05f, 0.96f, 0f});
        stubChatClient(new RagModelOutput(
                "पीएम-किसान योजना के तहत पात्र किसानों को सालाना 6000 रुपये तीन किस्तों में मिलते हैं।",
                List.of("EVIDENCE_1"),
                true, false, false
        ));

        ChatResponse response = assistantService.chat(new ChatRequest(hindiQuestion));

        ArgumentCaptor<String> systemPromptCaptor = ArgumentCaptor.forClass(String.class);
        verify(requestSpec).system(systemPromptCaptor.capture());
        assertTrue(systemPromptCaptor.getValue().contains("Hindi"));

        assertEquals("hi", response.language());
        assertEquals(1, response.citations().size());
        assertEquals("pmkisan-en", response.citations().get(0).documentId());
    }

    @Test
    void returnsSafeFallbackWithoutCallingGeminiWhenKnowledgeBaseIsEmpty() {
        ChatResponse response = assistantService.chat(new ChatRequest("What is PMFBY premium rate?"));

        verifyNoInteractions(embeddingModel, chatClient);
        assertFalse(response.retrievalInfo().grounded());
        assertEquals("EMPTY_KNOWLEDGE_BASE", response.retrievalInfo().status());
        assertTrue(response.citations().isEmpty());
        assertTrue(response.needsEscalation());
    }

    @Test
    void returnsSafeFallbackWhenSimilarityIsBelowThreshold() {
        indexSampleDocument("icar-1", KnowledgeSource.ICAR, true,
                "Soybean sowing advice.", new float[]{1f, 0f, 0f});
        when(embeddingModel.embed("Unrelated question about wheat")).thenReturn(new float[]{0f, 1f, 0f});

        ChatResponse response = assistantService.chat(new ChatRequest("Unrelated question about wheat"));

        verifyNoInteractions(chatClient);
        assertEquals("BELOW_THRESHOLD", response.retrievalInfo().status());
        assertTrue(response.citations().isEmpty());
        assertTrue(response.needsEscalation());
    }

    @Test
    void discardsInactiveDocumentsBeforeGeneration() {
        indexSampleDocument("inactive-1", KnowledgeSource.ICAR, false,
                "Old inactive circular.", new float[]{1f, 0f, 0f});
        when(embeddingModel.embed("Tell me about ICAR circular")).thenReturn(new float[]{1f, 0f, 0f});

        ChatResponse response = assistantService.chat(new ChatRequest("Tell me about ICAR circular"));

        verifyNoInteractions(chatClient);
        assertTrue(response.citations().isEmpty());
        assertFalse(response.retrievalInfo().grounded());
    }

    @Test
    void dropsHallucinatedCitationIdsAndRefusesUngroundedAnswer() {
        indexSampleDocument("pmfby-1", KnowledgeSource.PMFBY, true,
                "PMFBY guideline excerpt.", new float[]{1f, 0f, 0f});
        when(embeddingModel.embed("What is the PMFBY claim deadline?")).thenReturn(new float[]{1f, 0f, 0f});
        stubChatClient(new RagModelOutput(
                "Fabricated claim deadline answer.",
                List.of("EVIDENCE_99", "https://fake-site.example/doc.pdf"),
                true, false, false
        ));

        ChatResponse response = assistantService.chat(new ChatRequest("What is the PMFBY claim deadline?"));

        assertTrue(response.citations().isEmpty());
        assertFalse(response.retrievalInfo().grounded());
        assertEquals("NO_VALID_CITATIONS", response.retrievalInfo().status());
        assertTrue(response.needsEscalation());
    }

    @Test
    void flagsClarificationAndCaseSpecificEscalation() {
        indexSampleDocument("pmkisan-1", KnowledgeSource.PM_KISAN, true,
                "General PM-KISAN eligibility criteria.", new float[]{1f, 0f, 0f});
        when(embeddingModel.embed(anyString())).thenReturn(new float[]{1f, 0f, 0f});
        stubChatClient(new RagModelOutput(
                "Please check official eligibility criteria.",
                List.of("EVIDENCE_1"),
                true, false, false
        ));

        ChatResponse escalation = assistantService.chat(
                new ChatRequest("Why was my claim rejected and my bank account installment not received?")
        );
        assertTrue(escalation.needsEscalation());
        assertTrue(escalation.answer().contains("KVK"));

        ChatResponse unclear = assistantService.chat(new ChatRequest("Help me"));
        assertTrue(unclear.needsClarification());
    }

    @Test
    void appendsEscalationNoteWhenInsufficientEvidenceHasValidCitations() {
        indexSampleDocument("pmfby-1", KnowledgeSource.PMFBY, true,
                "PMFBY general overview.", new float[]{1f, 0f, 0f});
        when(embeddingModel.embed("What is the exact state subsidy rate for onion under PMFBY?"))
                .thenReturn(new float[]{1f, 0f, 0f});
        stubChatClient(new RagModelOutput(
                "The indexed document only provides a general overview and does not list state-specific rates.",
                List.of("EVIDENCE_1"),
                false, false, false
        ));

        ChatResponse response = assistantService.chat(
                new ChatRequest("What is the exact state subsidy rate for onion under PMFBY?")
        );

        assertEquals("INSUFFICIENT_EVIDENCE", response.retrievalInfo().status());
        assertFalse(response.retrievalInfo().grounded());
        assertTrue(response.needsEscalation());
        assertEquals(1, response.citations().size());
        assertEquals("pmfby-1", response.citations().get(0).documentId());
        assertTrue(response.answer().contains("The indexed document only provides a general overview"));
        assertTrue(response.answer().contains(new UncertaintyEvaluator().escalationSuffix(Language.ENGLISH)));
    }

    @Test
    void returnsInsufficientEvidenceMessageWithoutDuplicateNoteWhenNoCitations() {
        indexSampleDocument("pmfby-1", KnowledgeSource.PMFBY, true,
                "PMFBY general overview.", new float[]{1f, 0f, 0f});
        when(embeddingModel.embed("What is the PMFBY payout timeline?"))
                .thenReturn(new float[]{1f, 0f, 0f});
        stubChatClient(new RagModelOutput(
                "Not enough evidence to answer.",
                List.of(),
                false, false, false
        ));

        ChatResponse response = assistantService.chat(
                new ChatRequest("What is the PMFBY payout timeline?")
        );

        String expected = new UncertaintyEvaluator().insufficientEvidenceMessage(Language.ENGLISH);
        assertEquals("INSUFFICIENT_EVIDENCE", response.retrievalInfo().status());
        assertTrue(response.needsEscalation());
        assertTrue(response.citations().isEmpty());
        assertEquals(expected, response.answer());
    }

    @Test
    void doesNotAppendEscalationNoteWhenSufficientEvidenceWithValidCitations() {
        indexSampleDocument("pmfby-1", KnowledgeSource.PMFBY, true,
                "Kharif crop insurance premium is 2 percent.", new float[]{1f, 0f, 0f});
        when(embeddingModel.embed("What is the PMFBY Kharif premium?"))
                .thenReturn(new float[]{1f, 0f, 0f});
        stubChatClient(new RagModelOutput(
                "For Kharif crops under PMFBY, the premium is 2%.",
                List.of("EVIDENCE_1"),
                true, false, false
        ));

        ChatResponse response = assistantService.chat(new ChatRequest("What is the PMFBY Kharif premium?"));

        assertEquals("GROUNDED", response.retrievalInfo().status());
        assertTrue(response.retrievalInfo().grounded());
        assertFalse(response.needsEscalation());
        assertEquals(1, response.citations().size());
        assertEquals("For Kharif crops under PMFBY, the premium is 2%.", response.answer());
        assertFalse(response.answer().contains(new UncertaintyEvaluator().escalationSuffix(Language.ENGLISH)));
    }

    @Test
    void doesNotDuplicateEscalationNoteWhenAnswerAlreadyContainsIt() {
        indexSampleDocument("pmfby-1", KnowledgeSource.PMFBY, true,
                "PMFBY general overview.", new float[]{1f, 0f, 0f});
        when(embeddingModel.embed("What is the exact state subsidy rate for onion under PMFBY?"))
                .thenReturn(new float[]{1f, 0f, 0f});
        String suffix = new UncertaintyEvaluator().escalationSuffix(Language.ENGLISH);
        String modelAnswer = "The excerpt lacks state-specific details. " + suffix;
        stubChatClient(new RagModelOutput(
                modelAnswer,
                List.of("EVIDENCE_1"),
                false, false, true
        ));

        ChatResponse response = assistantService.chat(
                new ChatRequest("What is the exact state subsidy rate for onion under PMFBY?")
        );

        assertTrue(response.needsEscalation());
        assertEquals(1, response.citations().size());
        assertEquals(modelAnswer, response.answer());
        int firstOccurrence = response.answer().indexOf(suffix);
        assertEquals(firstOccurrence, response.answer().lastIndexOf(suffix));
    }

    private void stubChatClient(RagModelOutput output) {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.entity(RagModelOutput.class)).thenReturn(output);
    }

    private void indexSampleDocument(
            String id, KnowledgeSource source, boolean active, String content, float[] vector
    ) {
        DocumentMetadata metadata = new DocumentMetadata(
                id,
                "Official Document " + id,
                source,
                "https://pmfby.gov.in/" + id,
                "Agriculture",
                Language.ENGLISH,
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 6, 15),
                "v1",
                active,
                "checksum-" + id,
                1,
                Instant.now()
        );
        metadataRepository.save(metadata);
        vectorStoreRepository.upsertDocumentChunks(id, List.of(
                new VectorChunkRecord(id + ":0", metadata, 0, 3, "Section 2", content, vector)
        ));
    }
}
