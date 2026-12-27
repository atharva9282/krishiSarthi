package com.krishisaarthi.backend.conversation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateConversationSessionRequest(

        @NotBlank(message = "Conversation title is required")
        @Size(max = 160, message = "Title cannot exceed 160 characters")
        String title

) {}