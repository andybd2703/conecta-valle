CREATE TABLE publication_favorites (
    user_id BIGINT NOT NULL,
    publication_id BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (user_id, publication_id),

    CONSTRAINT fk_publication_favorites_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE CASCADE,

    CONSTRAINT fk_publication_favorites_publication
        FOREIGN KEY (publication_id)
        REFERENCES publications (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_publication_favorites_user_created
    ON publication_favorites (user_id, created_at DESC);
