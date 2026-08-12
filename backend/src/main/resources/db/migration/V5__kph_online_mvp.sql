-- F4-KPH-01: store-scoped online KPH records and private photo metadata.
-- Binary media is stored by the configured private media adapter; PostgreSQL
-- keeps the record, checksums and ordered references only.

CREATE TABLE kph_records (
    id UUID PRIMARY KEY,
    store_id UUID NOT NULL REFERENCES stores (id),
    created_by UUID NOT NULL REFERENCES app_users (id),
    type VARCHAR(8) NOT NULL CHECK (type IN ('TPCN', 'TPTS')),
    detected_date DATE NOT NULL,
    quantity NUMERIC(12, 3) NOT NULL CHECK (quantity > 0),
    unit VARCHAR(8) NOT NULL CHECK (unit IN ('EA', 'kg')),
    condition_code VARCHAR(32) NOT NULL,
    condition_detail TEXT,
    resolution_code VARCHAR(32) NOT NULL,
    resolution_detail TEXT,
    scanned_barcode TEXT,
    catalog_lookup_status VARCHAR(16) NOT NULL CHECK (catalog_lookup_status IN ('FOUND', 'NOT_FOUND', 'MANUAL')),
    catalog_product_id UUID,
    catalog_version_id UUID,
    snapshot_sku_code TEXT,
    snapshot_product_name TEXT,
    snapshot_supplier_code TEXT,
    snapshot_supplier_name TEXT,
    note TEXT,
    lifecycle_state VARCHAR(16) NOT NULL DEFAULT 'SUBMITTED'
        CHECK (lifecycle_state IN ('SUBMITTED', 'INVALIDATED')),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX kph_records_store_created_idx ON kph_records (store_id, created_at DESC);
CREATE INDEX kph_records_creator_idx ON kph_records (created_by, created_at DESC);

CREATE TABLE kph_photos (
    id UUID PRIMARY KEY,
    kph_record_id UUID NOT NULL REFERENCES kph_records (id),
    ordinal INTEGER NOT NULL CHECK (ordinal BETWEEN 1 AND 3),
    original_storage_key TEXT NOT NULL UNIQUE,
    stamped_storage_key TEXT NOT NULL UNIQUE,
    content_type VARCHAR(64) NOT NULL CHECK (content_type = 'image/jpeg'),
    original_size_bytes BIGINT NOT NULL CHECK (original_size_bytes > 0),
    stamped_size_bytes BIGINT NOT NULL CHECK (stamped_size_bytes > 0),
    original_sha256 VARCHAR(64) NOT NULL CHECK (original_sha256 ~ '^[0-9a-f]{64}$'),
    stamped_sha256 VARCHAR(64) NOT NULL CHECK (stamped_sha256 ~ '^[0-9a-f]{64}$'),
    captured_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE (kph_record_id, ordinal)
);
