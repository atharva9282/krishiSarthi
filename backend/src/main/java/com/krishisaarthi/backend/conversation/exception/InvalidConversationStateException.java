package com.krishisaarthi.backend.conversation.exception;

public class InvalidConversationStateException
        extends RuntimeException {

    public InvalidConversationStateException(String message) {
        super(message);
    }
}