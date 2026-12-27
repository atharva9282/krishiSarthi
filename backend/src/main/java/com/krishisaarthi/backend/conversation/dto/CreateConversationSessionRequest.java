package com.krishisaarthi.backend.conversation.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateConversationSessionRequest(

        @Size(max = 160)
        String title,
        String languageCode

) {}