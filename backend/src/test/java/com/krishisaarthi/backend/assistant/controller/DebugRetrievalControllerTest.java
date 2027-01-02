package com.krishisaarthi.backend.assistant.controller;

import com.krishisaarthi.backend.assistant.service.RagRetrievalService;
import com.krishisaarthi.backend.assistant.service.RetrievalResult;
import com.krishisaarthi.backend.common.exception.GlobalExceptionHandler;
import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import com.krishisaarthi.backend.knowledge.model.KnowledgeSource;
import com.krishisaarthi.backend.knowledge.model.Language;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DebugRetrievalControllerTest {

    @Mock
    private RagRetrievalService retrievalService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new DebugRetrievalController(retrievalService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void defaultsToUnfilteredInspectionAndPreservesMetadataAndPageNumbers() throws Exception {
        DocumentMetadata metadata = new DocumentMetadata(
                "doc-sca",
                "SCA Guidelines 2025-26",
                KnowledgeSource.MOAFW,
                null,
                "Digital Agriculture / Agri Stack",
                Language.ENGLISH,
                null,
                LocalDate.of(2026, 12, 30),
                "2025-26",
                true,
                "checksum-1",
                43,
                Instant.now()
        );
        VectorChunkRecord chunkHigh = new VectorChunkRecord(
                "doc-sca:0", metadata, 0, 1, null, "Digital Agriculture Mission", new float[]{1f, 0f}
        );
        VectorChunkRecord chunkLow = new VectorChunkRecord(
                "doc-sca:1", metadata, 1, 2, "Incentives", "Below threshold excerpt", new float[]{0.6f, 0.8f}
        );
        RetrievalResult result = new RetrievalResult(
                List.of(new RetrievedChunk(chunkHigh, 0.72), new RetrievedChunk(chunkLow, 0.60)),
                2, 0, 0.72, -1.0, false
        );

        when(retrievalService.getTopK()).thenReturn(5);
        when(retrievalService.getMinSimilarityThreshold()).thenReturn(0.65);
        when(retrievalService.retrieve("What is Agri Stack?", 5, -1.0)).thenReturn(result);

        mockMvc.perform(post("/api/v1/debug/retrieval")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"What is Agri Stack?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.query").value("What is Agri Stack?"))
                .andExpect(jsonPath("$.data.topK").value(5))
                .andExpect(jsonPath("$.data.configuredThreshold").value(0.65))
                .andExpect(jsonPath("$.data.appliedThreshold").value(-1.0))
                .andExpect(jsonPath("$.data.retrievalCount").value(2))
                .andExpect(jsonPath("$.data.retrievalLatencyMs").isNumber())
                .andExpect(jsonPath("$.data.results[0].rank").value(1))
                .andExpect(jsonPath("$.data.results[0].chunkId").value("doc-sca:0"))
                .andExpect(jsonPath("$.data.results[0].pageNumber").value(1))
                .andExpect(jsonPath("$.data.results[0].sourceName").value("MoA&FW"))
                .andExpect(jsonPath("$.data.results[0].passesConfiguredThreshold").value(true))
                .andExpect(jsonPath("$.data.results[0].embedding").doesNotExist())
                .andExpect(jsonPath("$.data.results[1].rank").value(2))
                .andExpect(jsonPath("$.data.results[1].pageNumber").value(2))
                .andExpect(jsonPath("$.data.results[1].passesConfiguredThreshold").value(false));
    }

    @Test
    void honorsApplyThresholdAndCustomTopKAndMinSimilarity() throws Exception {
        when(retrievalService.getMinSimilarityThreshold()).thenReturn(0.65);
        when(retrievalService.retrieve("eligibility", 3, 0.65))
                .thenReturn(new RetrievalResult(List.of(), 0, 0, 0.0, 0.65, false));
        when(retrievalService.retrieve("eligibility", 2, 0.50))
                .thenReturn(new RetrievalResult(List.of(), 0, 0, 0.0, 0.50, false));

        mockMvc.perform(post("/api/v1/debug/retrieval")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"eligibility\",\"topK\":3,\"applyThreshold\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.appliedThreshold").value(0.65))
                .andExpect(jsonPath("$.data.retrievalCount").value(0));

        mockMvc.perform(post("/api/v1/debug/retrieval")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"eligibility\",\"topK\":2,\"minSimilarity\":0.50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.appliedThreshold").value(0.50))
                .andExpect(jsonPath("$.data.topK").value(2));
    }

    @Test
    void rejectsInvalidQueryTopKAndThresholdWithBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/debug/retrieval")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.query").value("Query is required"));

        mockMvc.perform(post("/api/v1/debug/retrieval")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"valid\",\"topK\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.topK").exists());

        mockMvc.perform(post("/api/v1/debug/retrieval")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"valid\",\"topK\":21}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.topK").exists());

        mockMvc.perform(post("/api/v1/debug/retrieval")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"valid\",\"minSimilarity\":1.5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.minSimilarity").exists());
    }

    @Test
    void controllerIsDisabledByDefaultAndEnabledOnlyWhenFlagIsTrue() {
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withBean(RagRetrievalService.class, () -> mock(RagRetrievalService.class))
                .withBean(DebugRetrievalController.class);

        runner.run(ctx -> assertFalse(ctx.containsBean("debugRetrievalController")));
        runner.withPropertyValues("krishisaarthi.debug.retrieval.enabled=true")
                .run(ctx -> assertTrue(ctx.containsBean("debugRetrievalController")));
    }
}
