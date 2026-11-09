-- Optional localized display fields for the M3 catalog. The primary catalog
-- tables remain the English source of truth; absent rows/fields fall back to
-- those values in the service layer. A single resource-aware table permits
-- batched lookup across pages without adding collection relationships to the
-- catalog entities.
CREATE TABLE catalog_translations (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    resource_type TEXT NOT NULL CHECK (resource_type IN ('CITY', 'HOTEL', 'RESTAURANT', 'PLACE', 'TRANSPORT')),
    resource_id   UUID NOT NULL,
    language      VARCHAR(2) NOT NULL CHECK (language IN ('en', 'fr', 'ar')),
    name          TEXT,
    description   TEXT,
    stadium_name  TEXT,
    cuisine       TEXT,
    line_name     TEXT,
    from_area     TEXT,
    to_area       TEXT,
    created_at    TIMESTAMPTZ NOT NULL,
    updated_at    TIMESTAMPTZ,
    CONSTRAINT uq_catalog_translations_resource_language UNIQUE (resource_type, resource_id, language),
    CONSTRAINT ck_catalog_translations_nonempty CHECK (
        name IS NOT NULL OR description IS NOT NULL OR stadium_name IS NOT NULL
        OR cuisine IS NOT NULL OR line_name IS NOT NULL OR from_area IS NOT NULL OR to_area IS NOT NULL)
);

CREATE INDEX idx_catalog_translations_lookup
    ON catalog_translations (resource_type, language, resource_id);
