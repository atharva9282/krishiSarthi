CREATE TABLE farmer_profiles (
                                 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                 user_id UUID NOT NULL,

                                 full_name VARCHAR(120) NOT NULL,

                                 phone_number VARCHAR(16),

                                 preferred_language VARCHAR(5) NOT NULL DEFAULT 'en',

                                 state VARCHAR(100) NOT NULL,

                                 district VARCHAR(100) NOT NULL,

                                 village VARCHAR(120) NOT NULL,

                                 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                 updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                 CONSTRAINT uk_farmer_profiles_user UNIQUE (user_id),

                                 CONSTRAINT fk_farmer_profiles_user
                                     FOREIGN KEY (user_id)
                                         REFERENCES users(id)
                                         ON DELETE CASCADE,

                                 CONSTRAINT chk_farmer_profiles_language
                                     CHECK (preferred_language IN ('en', 'hi', 'mr'))
);