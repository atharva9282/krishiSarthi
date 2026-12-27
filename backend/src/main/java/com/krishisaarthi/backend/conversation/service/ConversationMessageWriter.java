package com.krishisaarthi.backend.conversation.service;

import com.krishisaarthi.backend.conversation.dto.ChatMessageResponse;

import java.util.Map;
import java.util.UUID;

public interface ConversationMessageWriter {

    ChatMessageResponse appendUserMessage(
            UUID userId,
            UUID sessionId,
            String content
    );

    ChatMessageResponse appendAssistantMessage(
            UUID userId,
            UUID sessionId,
            String content,
            Map<String, Object> metadata
    );
}