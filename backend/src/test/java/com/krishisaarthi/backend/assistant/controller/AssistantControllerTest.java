package com.krishisaarthi.backend.assistant.controller;

import com.krishisaarthi.backend.assistant.dto.ChatRequest;
import com.krishisaarthi.backend.assistant.dto.ChatResponse;
import com.krishisaarthi.backend.assistant.dto.CitationDto;
import com.krishisaarthi.backend.assistant.dto.RetrievalInfoDto;
import com.krishisaarthi.backend.assistant.service.AssistantService;
import com.krishisaarthi.backend.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AssistantControllerTest {

    @Mock
    private AssistantService assistantService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new AssistantController(assistantService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void returnsGroundedChatResponseInStandardApiEnvelope() throws Exception {
        ChatResponse response = new ChatResponse(
                "Kharif premium is 2%.",
                "en",
                List.of(new CitationDto(
                        "doc-1", "PMFBY Guidelines", "PMFBY",
                        "https://pmfby.gov.in/doc-1", 4, "Premium", LocalDate.of(2025, 6, 15)
                )),
                false,
                false,
                new RetrievalInfoDto(1, 0, 0.92, 0.65, true, "GROUNDED")
        );
        when(assistantService.chat(any(ChatRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/assistant/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is the PMFBY Kharif premium?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.answer").value("Kharif premium is 2%."))
                .andExpect(jsonPath("$.data.language").value("en"))
                .andExpect(jsonPath("$.data.citations[0].sourceName").value("PMFBY"))
                .andExpect(jsonPath("$.data.citations[0].pageNumber").value(4))
                .andExpect(jsonPath("$.data.needsClarification").value(false))
                .andExpect(jsonPath("$.data.needsEscalation").value(false))
                .andExpect(jsonPath("$.data.retrievalInfo.status").value("GROUNDED"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void rejectsBlankQuestionWithValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/assistant/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.question").value("Question is required"));
    }

    @Test
    void rejectsUnsupportedLanguageWithBadRequest() throws Exception {
        when(assistantService.chat(any(ChatRequest.class)))
                .thenThrow(new IllegalArgumentException("Unsupported language 'fr'. Supported languages: en, hi, mr"));

        mockMvc.perform(post("/api/v1/assistant/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is crop rotation?\",\"language\":\"fr\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Unsupported language 'fr'. Supported languages: en, hi, mr"));
    }
}
