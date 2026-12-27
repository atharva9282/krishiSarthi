package com.krishisaarthi.backend.conversation.entity;

import jakarta.persistence.*;

import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(name = "chat_messages")
@Getter
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private ConversationSession session;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MessageSender sender;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ChatMessage() {
        // Required by JPA
    }

    public ChatMessage(ConversationSession session, MessageSender sender, String content, Map<String, Object> metadata) {
        this.session = session;
        this.sender = sender;
        this.content = content;
        this.metadata = metadata;
    }

    public ChatMessage(
            ConversationSession session,
            MessageSender sender,
            String content
    ) {
        this.session = session;
        this.sender = sender;
        this.content = content.strip();
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }
}