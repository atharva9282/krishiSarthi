CREATE TABLE users (
                       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                       email VARCHAR(320) NOT NULL,

                       password_hash VARCHAR(255) NOT NULL,

                       role VARCHAR(32) NOT NULL,

                       enabled BOOLEAN NOT NULL DEFAULT TRUE,

                       created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT uk_users_email UNIQUE (email),

                       CONSTRAINT chk_users_email_lowercase
                           CHECK (email = LOWER(email)),

                       CONSTRAINT chk_users_role
                           CHECK (
                               role IN (
                                        'FARMER',
                                        'AGRICULTURE_EXPERT',
                                        'ADMIN'
                                   )
                               )
);

CREATE INDEX idx_users_role ON users(role);