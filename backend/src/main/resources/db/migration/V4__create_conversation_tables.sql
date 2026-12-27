-- Conversation sessions
CREATE TABLE conversation_sessions (

                                       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                       user_id UUID NOT NULL,

                                       title VARCHAR(160) NOT NULL DEFAULT 'New conversation',

                                       status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',

                                       language_code VARCHAR(5) NOT NULL DEFAULT 'en',

                                       created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                       updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                       last_message_at TIMESTAMPTZ,

                                       CONSTRAINT fk_conversation_sessions_user
                                           FOREIGN KEY (user_id)
                                               REFERENCES users(id)
                                               ON DELETE CASCADE,

                                       CONSTRAINT chk_conversation_session_status
                                           CHECK (status IN ('ACTIVE', 'ARCHIVED')),

                                       CONSTRAINT chk_conversation_language
                                           CHECK (language_code IN ('en', 'hi', 'mr'))
);


-- Chat messages
CREATE TABLE chat_messages (

                               id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                               session_id UUID NOT NULL,

                               sender VARCHAR(16) NOT NULL,

                               content TEXT NOT NULL,

                               created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               metadata JSONB,

                               CONSTRAINT fk_chat_messages_session
                                   FOREIGN KEY (session_id)
                                       REFERENCES conversation_sessions(id)
                                       ON DELETE CASCADE,

                               CONSTRAINT chk_chat_message_sender
                                   CHECK (sender IN ('USER', 'ASSISTANT')),


                               CONSTRAINT chk_chat_message_content
                                   CHECK (length(btrim(content)) > 0)
);


-- Indexes for efficient retrieval

CREATE INDEX idx_conversation_sessions_user_updated
    ON conversation_sessions(user_id, updated_at DESC, id DESC);


CREATE INDEX idx_chat_messages_session_created
    ON chat_messages(session_id, created_at DESC, id DESC);