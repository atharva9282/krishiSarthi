package com.krishisaarthi.backend.conversation.dto;

import com.krishisaarthi.backend.conversation.entity.SessionStatus;

import java.time.Instant;
import java.util.UUID;

public record ConversationSessionResponse(

        UUID id,
        String title,
        SessionStatus status,
        String languageCode,
        Instant createdAt,
        Instant updatedAt,
        Instant lastMessageAt

) {}