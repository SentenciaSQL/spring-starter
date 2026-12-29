CREATE TABLE user_sessions (
    id             UUID         PRIMARY KEY,
    user_id        UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    device_name    VARCHAR(100),
    user_agent     VARCHAR(512),
    ip_address     VARCHAR(45),
    created_at     TIMESTAMPTZ  NOT NULL,
    last_used_at   TIMESTAMPTZ  NOT NULL,
    expires_at     TIMESTAMPTZ  NOT NULL,
    revoked_at     TIMESTAMPTZ,
    revoked_reason VARCHAR(50)
);
CREATE INDEX idx_user_sessions_user_id ON user_sessions (user_id);
CREATE INDEX idx_user_sessions_expires_at ON user_sessions (expires_at);

CREATE TABLE refresh_tokens (
    id         UUID        PRIMARY KEY,
    session_id UUID        NOT NULL REFERENCES user_sessions (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    CONSTRAINT uk_refresh_tokens_hash UNIQUE (token_hash)
);
CREATE INDEX idx_refresh_tokens_session_id ON refresh_tokens (session_id);

CREATE TABLE action_tokens (
    id         UUID        PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type       VARCHAR(30) NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    CONSTRAINT uk_action_tokens_hash UNIQUE (token_hash),
    CONSTRAINT ck_action_tokens_type CHECK (type IN ('ACCOUNT_ACTIVATION', 'EMAIL_VERIFICATION', 'PASSWORD_RESET'))
);
CREATE INDEX idx_action_tokens_user_type ON action_tokens (user_id, type);
CREATE INDEX idx_action_tokens_expires_at ON action_tokens (expires_at);

-- Single-row table guarding one-time initial administrator setup.
CREATE TABLE bootstrap_state (
    id               SMALLINT    PRIMARY KEY CHECK (id = 1),
    setup_token_hash VARCHAR(64),
    completed_at     TIMESTAMPTZ
);
INSERT INTO bootstrap_state (id) VALUES (1);
