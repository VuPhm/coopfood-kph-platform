-- F2-CAT-01: immutable catalog/import persistence contract.
-- All identifiers remain text so numeric spreadsheet cells cannot erase
-- leading zeroes before the importer has normalized them.

CREATE TABLE catalog_import_batches (
    id UUID PRIMARY KEY,
    checksum_sha256 VARCHAR(64) NOT NULL UNIQUE
        CHECK (checksum_sha256 ~ '^[0-9a-f]{64}$'),
    original_filename TEXT NOT NULL CHECK (btrim(original_filename) <> ''),
    content_type TEXT,
    file_size_bytes BIGINT NOT NULL CHECK (file_size_bytes >= 0),
    status VARCHAR(16) NOT NULL CHECK (status IN ('STAGED', 'VALIDATED', 'PUBLISHED', 'REJECTED')),
    validation_error_count INTEGER NOT NULL DEFAULT 0 CHECK (validation_error_count >= 0),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ
);

CREATE TABLE catalog_import_rows (
    batch_id UUID NOT NULL REFERENCES catalog_import_batches (id),
    row_number INTEGER NOT NULL CHECK (row_number > 0),
    raw_payload JSONB NOT NULL,
    normalized_payload JSONB,
    validation_messages JSONB NOT NULL DEFAULT '[]'::JSONB,
    status VARCHAR(16) NOT NULL CHECK (status IN ('VALID', 'WARNING', 'ERROR')),
    PRIMARY KEY (batch_id, row_number)
);

CREATE TABLE catalog_versions (
    id UUID PRIMARY KEY,
    version_number BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
    source_batch_id UUID NOT NULL UNIQUE REFERENCES catalog_import_batches (id),
    status VARCHAR(16) NOT NULL CHECK (status IN ('PUBLISHED', 'RETIRED')),
    is_current BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ NOT NULL,
    CHECK (status = 'PUBLISHED' OR NOT is_current)
);

-- Publication/rollback may retain historical versions, but there is only one
-- version visible to lookup at a time. The publish transaction flips this flag.
CREATE UNIQUE INDEX catalog_versions_one_current_idx
    ON catalog_versions (is_current)
    WHERE is_current;

CREATE TABLE suppliers (
    id UUID PRIMARY KEY,
    catalog_version_id UUID NOT NULL REFERENCES catalog_versions (id),
    supplier_code TEXT NOT NULL CHECK (supplier_code = btrim(supplier_code) AND supplier_code <> ''),
    supplier_name TEXT NOT NULL CHECK (btrim(supplier_name) <> ''),
    UNIQUE (catalog_version_id, id),
    UNIQUE (catalog_version_id, supplier_code)
);

CREATE TABLE products (
    id UUID PRIMARY KEY,
    catalog_version_id UUID NOT NULL REFERENCES catalog_versions (id),
    sku_code TEXT NOT NULL CHECK (sku_code = btrim(sku_code) AND sku_code <> ''),
    product_name TEXT NOT NULL CHECK (btrim(product_name) <> ''),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (catalog_version_id, id),
    UNIQUE (catalog_version_id, sku_code)
);

CREATE TABLE product_suppliers (
    product_id UUID NOT NULL REFERENCES products (id),
    supplier_id UUID NOT NULL REFERENCES suppliers (id),
    catalog_version_id UUID NOT NULL REFERENCES catalog_versions (id),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (product_id, supplier_id),
    FOREIGN KEY (product_id, catalog_version_id)
        REFERENCES products (id, catalog_version_id),
    FOREIGN KEY (supplier_id, catalog_version_id)
        REFERENCES suppliers (id, catalog_version_id)
);

CREATE UNIQUE INDEX product_suppliers_one_primary_idx
    ON product_suppliers (product_id)
    WHERE is_primary;

CREATE TABLE product_barcodes (
    product_id UUID NOT NULL REFERENCES products (id),
    catalog_version_id UUID NOT NULL REFERENCES catalog_versions (id),
    barcode TEXT NOT NULL CHECK (barcode = btrim(barcode) AND barcode <> ''),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (product_id, barcode),
    UNIQUE (catalog_version_id, product_id, barcode),
    FOREIGN KEY (product_id, catalog_version_id)
        REFERENCES products (id, catalog_version_id)
);

-- Inactive historical mappings may remain, but an active barcode can resolve
-- to only one product in the published catalog.
CREATE UNIQUE INDEX product_barcodes_one_active_idx
    ON product_barcodes (catalog_version_id, barcode)
    WHERE active;
