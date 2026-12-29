-- No foreign keys: audit history must outlive the records it describes
-- and be writable from an independent transaction.
CREATE TABLE audit_logs (
    id          UUID         PRIMARY KEY,
    event_type  VARCHAR(50)  NOT NULL,
    outcome     VARCHAR(10)  NOT NULL CHECK (outcome IN ('SUCCESS', 'FAILURE')),
    actor_id    UUID,
    actor_email VARCHAR(254),
    target_type VARCHAR(50),
    target_id   VARCHAR(100),
    details     VARCHAR(2000),
    ip_address  VARCHAR(45),
    user_agent  VARCHAR(512),
    occurred_at TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_audit_logs_occurred_at ON audit_logs (occurred_at DESC);
CREATE INDEX idx_audit_logs_event_type ON audit_logs (event_type, occurred_at DESC);
CREATE INDEX idx_audit_logs_actor_id ON audit_logs (actor_id, occurred_at DESC);
CREATE INDEX idx_audit_logs_target ON audit_logs (target_type, target_id);
