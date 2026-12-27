package com.krishisaarthi.backend.conversation.controller;

import com.krishisaarthi.backend.common.api.ApiResponse;
import com.krishisaarthi.backend.common.api.PageResponse;
import com.krishisaarthi.backend.conversation.dto.ConversationSessionResponse;
import com.krishisaarthi.backend.conversation.dto.CreateConversationSessionRequest;
import com.krishisaarthi.backend.conversation.dto.UpdateConversationSessionRequest;
import com.krishisaarthi.backend.conversation.service.ConversationSessionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/assistant/sessions")
public class ConversationSessionController {

    private final ConversationSessionService conversationSessionService;

    public ConversationSessionController(
            ConversationSessionService conversationSessionService
    ) {
        this.conversationSessionService = conversationSessionService;
    }

    /**
     * Create a new conversation session.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<ConversationSessionResponse>> createSession(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateConversationSessionRequest request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        ConversationSessionResponse response =
                conversationSessionService.createSession(userId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Conversation created successfully", response));
    }

    /**
     * Get all conversations belonging to the authenticated farmer.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ConversationSessionResponse>>> getSessions(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        PageResponse<ConversationSessionResponse> response =
                conversationSessionService.getUserSessions(userId, page, size);

        return ResponseEntity.ok(
                ApiResponse.success("Conversations retrieved successfully", response)
        );
    }

    /**
     * Get one conversation.
     */
    @GetMapping("/{sessionId}")
    public ResponseEntity<ApiResponse<ConversationSessionResponse>> getSession(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID sessionId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        ConversationSessionResponse response =
                conversationSessionService.getSession(userId, sessionId);

        return ResponseEntity.ok(
                ApiResponse.success("Conversation retrieved successfully", response)
        );
    }

    /**
     * Rename a conversation.
     */
    @PatchMapping("/{sessionId}")
    public ResponseEntity<ApiResponse<ConversationSessionResponse>> renameSession(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID sessionId,
            @Valid @RequestBody UpdateConversationSessionRequest request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        ConversationSessionResponse response =
                conversationSessionService.renameSession(userId, sessionId, request);

        return ResponseEntity.ok(
                ApiResponse.success("Conversation renamed successfully", response)
        );
    }

    /**
     * Archive a conversation.
     */
    @PostMapping("/{sessionId}/archive")
    public ResponseEntity<ApiResponse<ConversationSessionResponse>> archiveSession(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID sessionId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        ConversationSessionResponse response =
                conversationSessionService.archiveSession(userId, sessionId);

        return ResponseEntity.ok(
                ApiResponse.success("Conversation archived successfully", response)
        );
    }
}