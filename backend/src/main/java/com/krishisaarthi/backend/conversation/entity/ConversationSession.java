package com.krishisaarthi.backend.conversation.entity;

import com.krishisaarthi.backend.auth.entity.User;

import jakarta.persistence.*;

import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "conversation_sessions")
@Getter
public class ConversationSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 160)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SessionStatus status = SessionStatus.ACTIVE;

    @Column(name = "language_code", nullable = false, length = 5)
    private String languageCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "last_message_at")
    private Instant lastMessageAt;

    protected ConversationSession() {
        // Required by JPA
    }

    public ConversationSession(
            User user,
            String title,
            String languageCode
    ) {
        this.user = user;
        this.title = (title == null || title.isBlank())
                ? "New conversation"
                : title.trim();
        this.languageCode = languageCode;
        this.status = SessionStatus.ACTIVE;
    }

    public void rename(String title) {
        this.title = title.trim();
    }

    public void archive() {
        this.status = SessionStatus.ARCHIVED;
    }

    public void recordMessage(Instant messageTime) {
        if (this.status != SessionStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Cannot add messages to an archived conversation"
            );
        }

        this.lastMessageAt = messageTime;
        this.updatedAt = messageTime;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}