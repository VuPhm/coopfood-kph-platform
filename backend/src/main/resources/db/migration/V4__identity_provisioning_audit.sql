-- F3-ID-02: server-owned provisioning changes and append-only audit metadata.
ALTER TABLE store_memberships
    ADD COLUMN updated_at TIMESTAMPTZ;

UPDATE store_memberships
SET updated_at = created_at
WHERE updated_at IS NULL;

ALTER TABLE store_memberships
    ALTER COLUMN updated_at SET NOT NULL;

CREATE TABLE audit_events (
    id UUID PRIMARY KEY,
    actor_user_id UUID REFERENCES app_users (id),
    action VARCHAR(64) NOT NULL CHECK (btrim(action) <> ''),
    target_type VARCHAR(64) NOT NULL CHECK (btrim(target_type) <> ''),
    target_id UUID NOT NULL,
    store_id UUID REFERENCES stores (id),
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX audit_events_target_idx ON audit_events (target_type, target_id, occurred_at);
CREATE INDEX audit_events_actor_idx ON audit_events (actor_user_id, occurred_at);
