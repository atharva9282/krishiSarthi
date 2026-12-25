package com.krishisaarthi.backend.assistant.controller;

import com.krishisaarthi.backend.assistant.dto.ChatRequest;
import com.krishisaarthi.backend.assistant.dto.ChatResponse;
import com.krishisaarthi.backend.assistant.service.AssistantService;
import com.krishisaarthi.backend.common.api.ApiResponse;
import com.krishisaarthi.backend.common.exception.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/assistant")
@Tag(name = "Assistant", description = "Multilingual RAG agricultural assistant endpoints")
public class AssistantController {

    private final AssistantService assistantService;

    public AssistantController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping("/chat")
    @Operation(
            summary = "Ask the KrishiSaarthi RAG assistant",
            description = "Retrieves verified ICAR/IMD/PM-KISAN/PMFBY chunks and returns a grounded answer with backend-validated citations."
    )
    public ApiResponse<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        ChatResponse response = assistantService.chat(request);
        return ApiResponse.success("Response generated successfully", response);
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
