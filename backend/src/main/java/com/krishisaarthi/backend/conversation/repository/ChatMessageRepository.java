package com.krishisaarthi.backend.conversation.repository;

import com.krishisaarthi.backend.conversation.entity.ChatMessage;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    Page<ChatMessage> findBySession_IdAndSession_User_Id(
            UUID sessionId,
            UUID userId,
            Pageable pageable
    );
}