package com.krishisaarthi.backend.conversation.controller;

import com.krishisaarthi.backend.common.api.ApiResponse;
import com.krishisaarthi.backend.common.api.PageResponse;
import com.krishisaarthi.backend.conversation.dto.ChatMessageResponse;
import com.krishisaarthi.backend.conversation.service.ConversationMessageService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/assistant/sessions/{sessionId}/messages")
public class ConversationMessageController {

    private final ConversationMessageService conversationMessageService;

    public ConversationMessageController(
            ConversationMessageService conversationMessageService
    ) {
        this.conversationMessageService = conversationMessageService;
    }

    /**
     * Get paginated messages for a conversation.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ChatMessageResponse>>> getMessages(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID sessionId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        PageResponse<ChatMessageResponse> response =
                conversationMessageService.getMessages(userId, sessionId, page, size);

        return ResponseEntity.ok(
                ApiResponse.success("Messages retrieved successfully", response)
        );
    }
}