-- F4-KPH-02: append-only lifecycle history for manager-authorized invalidation.
-- The current lifecycle state is retained; invalidation is not a hard delete.
CREATE TABLE kph_status_history (
    id UUID PRIMARY KEY,
    kph_record_id UUID NOT NULL REFERENCES kph_records (id),
    from_state VARCHAR(16) CHECK (from_state IS NULL OR from_state IN ('SUBMITTED', 'INVALIDATED')),
    to_state VARCHAR(16) NOT NULL CHECK (to_state IN ('SUBMITTED', 'INVALIDATED')),
    changed_by UUID NOT NULL REFERENCES app_users (id),
    reason TEXT,
    changed_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX kph_status_history_record_idx ON kph_status_history (kph_record_id, changed_at);
