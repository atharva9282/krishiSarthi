package com.krishisaarthi.backend.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for submitting a question to the KrishiSaarthi RAG assistant.
 *
 * @param question user question in English, Hindi, or Marathi
 * @param language optional preferred language override ("en", "hi", "mr", or display name)
 */
public record ChatRequest(
        @NotBlank(message = "Question is required")
        @Size(max = 2000, message = "Question must not exceed 2000 characters")
        String question,
        @Size(max = 20, message = "Language must not exceed 20 characters")
        String language
) {
    public ChatRequest(String question) {
        this(question, null);
    }
}
