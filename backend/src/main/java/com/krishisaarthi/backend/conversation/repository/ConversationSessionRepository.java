package com.krishisaarthi.backend.conversation.repository;

import com.krishisaarthi.backend.conversation.entity.ConversationSession;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ConversationSessionRepository extends JpaRepository<ConversationSession, UUID> {

    Page<ConversationSession> findByUser_Id(UUID userId, Pageable pageable);

    Optional<ConversationSession> findByIdAndUser_Id(UUID sessionId, UUID userId);
}