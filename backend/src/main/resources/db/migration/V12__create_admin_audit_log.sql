CREATE TABLE admin_audit_log (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    actor_id BIGINT NOT NULL,
    action VARCHAR(50) NOT NULL,
    target_type VARCHAR(30) NOT NULL,
    target_id VARCHAR(64) NOT NULL,
    detail VARCHAR(500),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_admin_audit_actor
        FOREIGN KEY (actor_id)
        REFERENCES users (id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_admin_audit_created
    ON admin_audit_log (created_at DESC, id DESC);
