CREATE TABLE auth_sessions (
    id UUID PRIMARY KEY,

    user_id BIGINT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    expires_at TIMESTAMPTZ NOT NULL,

    revoked_at TIMESTAMPTZ,

    CONSTRAINT fk_auth_sessions_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_auth_sessions_expiration
        CHECK (expires_at > created_at),

    CONSTRAINT chk_auth_sessions_revocation
        CHECK (
            revoked_at IS NULL
            OR revoked_at >= created_at
        )
);


CREATE INDEX idx_auth_sessions_user_id
    ON auth_sessions(user_id);


CREATE INDEX idx_auth_sessions_expires_at
    ON auth_sessions(expires_at);


CREATE TABLE refresh_tokens (
    id BIGINT GENERATED ALWAYS AS IDENTITY
        PRIMARY KEY,

    session_id UUID NOT NULL,

    token_hash VARCHAR(64) NOT NULL UNIQUE,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    used_at TIMESTAMPTZ,

    CONSTRAINT fk_refresh_tokens_session
        FOREIGN KEY (session_id)
        REFERENCES auth_sessions(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_refresh_tokens_hash
        CHECK (token_hash ~ '^[0-9a-f]{64}$'),

    CONSTRAINT chk_refresh_tokens_used_at
        CHECK (
            used_at IS NULL
            OR used_at >= created_at
        )
);


CREATE INDEX idx_refresh_tokens_session_id
    ON refresh_tokens(session_id);


CREATE UNIQUE INDEX uq_refresh_tokens_unused_session
    ON refresh_tokens(session_id)
    WHERE used_at IS NULL;