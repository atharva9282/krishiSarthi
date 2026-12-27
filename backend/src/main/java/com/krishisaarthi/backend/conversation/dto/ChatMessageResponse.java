package com.krishisaarthi.backend.conversation.dto;

import com.krishisaarthi.backend.conversation.entity.MessageSender;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ChatMessageResponse(

        UUID id,
        MessageSender sender,
        String content,
        Map<String, Object> metadata,
        Instant createdAt

) {}