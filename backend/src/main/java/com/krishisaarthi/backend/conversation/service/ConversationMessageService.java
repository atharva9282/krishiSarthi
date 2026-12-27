package com.krishisaarthi.backend.conversation.service;

import com.krishisaarthi.backend.common.api.PageResponse;
import com.krishisaarthi.backend.common.exception.InvalidRequestException;
import com.krishisaarthi.backend.conversation.dto.ChatMessageResponse;
import com.krishisaarthi.backend.conversation.entity.ChatMessage;
import com.krishisaarthi.backend.conversation.entity.ConversationSession;
import com.krishisaarthi.backend.conversation.entity.MessageSender;
import com.krishisaarthi.backend.conversation.entity.SessionStatus;
import com.krishisaarthi.backend.conversation.exception.InvalidConversationStateException;
import com.krishisaarthi.backend.conversation.repository.ChatMessageRepository;
import com.krishisaarthi.backend.conversation.repository.ConversationSessionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.aspectj.weaver.model.AsmRelationshipUtils.MAX_MESSAGE_LENGTH;
import static org.hibernate.dialect.SybaseASEDialect.MAX_PAGE_SIZE;

@Service
public class ConversationMessageService implements ConversationMessageWriter{

    private final ChatMessageRepository messageRepository;
    private final ConversationSessionRepository sessionRepository;

    public ConversationMessageService(ChatMessageRepository messageRepository, ConversationSessionRepository sessionRepository) {
        this.messageRepository = messageRepository;
        this.sessionRepository = sessionRepository;
    }


    @Override
    @Transactional
    public ChatMessageResponse appendUserMessage(UUID userId, UUID sessionId, String content) {
        return appendMessage(
                userId,
                sessionId,
                MessageSender.USER,
                content,
                Map.of()
        );
    }

    @Override
    @Transactional
    public ChatMessageResponse appendAssistantMessage(UUID userId, UUID sessionId, String content, Map<String, Object> metadata) {
        return appendMessage(
                userId,
                sessionId,
                MessageSender.ASSISTANT,
                content,
                metadata
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<ChatMessageResponse> getMessages(
            UUID userId,
            UUID sessionId,
            int page,
            int size
    ){

        // Verify that the session belongs to this user.
        findOwnedSession(userId, sessionId);

        Pageable pageable = createPageable(page, size);

        Page<ChatMessage> messages =
                messageRepository.findBySession_IdAndSession_User_Id(
                        sessionId,
                        userId,
                        pageable
                );

        return PageResponse.from(messages, this::mapToResponse);
    }


    private ChatMessageResponse appendMessage(
            UUID userId,
            UUID sessionId,
            MessageSender sender,
            String content,
            Map<String, Object> metadata
    ) {

        validateContent(content);

        ConversationSession session =
                findOwnedSession(userId, sessionId);

        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw new InvalidConversationStateException(
                    "Archived conversations cannot receive new messages"
            );
        }

        Instant messageTime = Instant.now();

        ChatMessage message = new ChatMessage(
                session,
                sender,
                content,
                metadata
        );

        session.recordMessage(messageTime);

        ChatMessage savedMessage =
                messageRepository.save(message);

        return mapToResponse(savedMessage);
    }


    private ConversationSession findOwnedSession(
            UUID userId,
            UUID sessionId
    ) {

        return sessionRepository
                .findByIdAndUser_Id(sessionId, userId)
                .orElseThrow(() ->
                        new com.krishisaarthi.backend.common.exception.ResourceNotFoundException(
                                "Conversation session not found"
                        )
                );
    }

    private void validateContent(String content) {

        if (content == null || content.isBlank()) {
            throw new InvalidRequestException(
                    "Message content cannot be empty"
            );
        }

        if (content.length() > MAX_MESSAGE_LENGTH) {
            throw new InvalidRequestException(
                    "Message cannot exceed 20000 characters"
            );
        }
    }

    private Pageable createPageable(int page, int size) {

        if (page < 0) {
            throw new InvalidRequestException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException(
                    "Page size must be between 1 and 50"
            );
        }

        Sort sort = Sort.by(
                Sort.Order.desc("createdAt"),
                Sort.Order.desc("id")
        );

        return PageRequest.of(page, size, sort);
    }

    private ChatMessageResponse mapToResponse(
            ChatMessage message
    ) {

        return new ChatMessageResponse(
                message.getId(),
                message.getSender(),
                message.getContent(),
                message.getMetadata() == null
                        ? Map.of()
                        : message.getMetadata(),
                message.getCreatedAt()
        );
    }

}
