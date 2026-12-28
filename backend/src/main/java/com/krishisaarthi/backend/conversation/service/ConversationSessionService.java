package com.krishisaarthi.backend.conversation.service;

import com.krishisaarthi.backend.auth.entity.User;
import com.krishisaarthi.backend.auth.repo.UserRepository;
import com.krishisaarthi.backend.common.api.PageResponse;
import com.krishisaarthi.backend.common.exception.InvalidRequestException;
import com.krishisaarthi.backend.common.exception.ResourceNotFoundException;
import com.krishisaarthi.backend.conversation.dto.ConversationSessionResponse;
import com.krishisaarthi.backend.conversation.dto.CreateConversationSessionRequest;
import com.krishisaarthi.backend.conversation.dto.UpdateConversationSessionRequest;
import com.krishisaarthi.backend.conversation.entity.ConversationSession;
import com.krishisaarthi.backend.conversation.repository.ConversationSessionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ConversationSessionService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ConversationSessionRepository sessionRepository;
    private final UserRepository userRepository;

    public ConversationSessionService(ConversationSessionRepository sessionRepository, UserRepository userRepository) {
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ConversationSessionResponse createSession(UUID userId, CreateConversationSessionRequest request)
    {
        User user = userRepository.findById(userId)
                .orElseThrow(()->new ResourceNotFoundException("User account not found"));

        String languageCode =
                request.languageCode() == null
                        ? "en"
                        : request.languageCode();

        ConversationSession session = new ConversationSession(
                user,
                request.title(),
                languageCode
        );

        return mapToResponse(sessionRepository.save(session));
    }

    @Transactional(readOnly = true)
    public PageResponse<ConversationSessionResponse> getUserSessions(UUID userId, int page, int size)
    {
        Pageable pageable = createPageable(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("updatedAt"),
                        Sort.Order.desc("id")
                )
        );

        Page<ConversationSession> sessions = sessionRepository.findByUser_Id(userId, pageable);

        return PageResponse.from(sessions, this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public ConversationSessionResponse getSession(
            UUID userId,
            UUID sessionId
    ) {

        ConversationSession session =
                findOwnedSession(userId, sessionId);

        return mapToResponse(session);
    }

    @Transactional
    public ConversationSessionResponse renameSession(
            UUID userId,
            UUID sessionId,
            UpdateConversationSessionRequest request
    ) {

        ConversationSession session =
                findOwnedSession(userId, sessionId);

        session.rename(request.title());

        return mapToResponse(sessionRepository.save(session));
    }

    @Transactional
    public ConversationSessionResponse archiveSession(
            UUID userId,
            UUID sessionId
    ) {

        ConversationSession session =
                findOwnedSession(userId, sessionId);

        session.archive();

        return mapToResponse(sessionRepository.save(session));
    }



    public ConversationSession findOwnedSession(
            UUID userId,
            UUID sessionId
    ) {

        return sessionRepository
                .findByIdAndUser_Id(sessionId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Conversation session not found"
                        )
                );
    }

    private Pageable createPageable(
            int page,
            int size,
            Sort sort
    ) {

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

        return PageRequest.of(page, size, sort);
    }


    private ConversationSessionResponse mapToResponse(
            ConversationSession session
    ) {

        return new ConversationSessionResponse(
                session.getId(),
                session.getTitle(),
                session.getStatus(),
                session.getLanguageCode(),
                session.getCreatedAt(),
                session.getUpdatedAt(),
                session.getLastMessageAt()
        );
    }
}
