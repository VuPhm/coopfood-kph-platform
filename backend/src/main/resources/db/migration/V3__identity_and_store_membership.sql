-- F3-ID-01: server-owned identity, global roles and store-scoped memberships.
-- Passwords are stored only as framework-generated hashes; sessions remain
-- server-side in the MVP and are not represented by a client-owned token table.

CREATE TABLE app_users (
    id UUID PRIMARY KEY,
    username TEXT NOT NULL CHECK (username = btrim(username) AND username <> ''),
    password_hash TEXT NOT NULL CHECK (btrim(password_hash) <> ''),
    display_name TEXT NOT NULL CHECK (btrim(display_name) <> ''),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    UNIQUE (username)
);

CREATE TABLE user_roles (
    user_id UUID NOT NULL REFERENCES app_users (id),
    role VARCHAR(32) NOT NULL CHECK (role IN ('CATALOG_ADMIN', 'CHAIN_ADMIN')),
    PRIMARY KEY (user_id, role)
);

CREATE TABLE stores (
    id UUID PRIMARY KEY,
    store_code TEXT NOT NULL CHECK (store_code = btrim(store_code) AND store_code <> ''),
    store_name TEXT NOT NULL CHECK (btrim(store_name) <> ''),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    UNIQUE (store_code)
);

CREATE TABLE store_memberships (
    user_id UUID NOT NULL REFERENCES app_users (id),
    store_id UUID NOT NULL REFERENCES stores (id),
    role VARCHAR(32) NOT NULL CHECK (role IN ('EMPLOYEE', 'STORE_MANAGER')),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (user_id, store_id)
);

CREATE INDEX store_memberships_store_idx ON store_memberships (store_id, active);
