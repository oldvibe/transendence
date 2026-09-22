-- V2: catalog schema — hotels, restaurants, transport, places (owner: M3)
-- Conventions (docs/database.md): UUID PKs, snake_case plural tables,
-- enums as TEXT + CHECK whitelist (never PostgreSQL enums),
-- created_at/updated_at TIMESTAMPTZ on every table.
-- Scales (frozen rule 2): coords NUMERIC(9,6), rating NUMERIC(3,2),
-- price NUMERIC(12,2), distance NUMERIC(7,2).
-- FKs target cities(id) created in V1 (owner: M1).

-- ---------------------------------------------------------------- hotels --
CREATE TABLE hotels (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    city_id         UUID NOT NULL REFERENCES cities(id),
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    image_url       VARCHAR(255),
    latitude        NUMERIC(9,6) NOT NULL,
    longitude       NUMERIC(9,6) NOT NULL,
    type            TEXT NOT NULL CHECK (type IN ('HOTEL', 'RIAD', 'APARTMENT', 'HOSTEL')),
    stars           INTEGER CHECK (stars BETWEEN 1 AND 5),
    price_per_night NUMERIC(12,2) NOT NULL,
    rating_avg      NUMERIC(3,2) NOT NULL CHECK (rating_avg BETWEEN 0 AND 5),
    distance_km     NUMERIC(7,2) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ
);

-- ----------------------------------------------------------- restaurants --
CREATE TABLE restaurants (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    city_id     UUID NOT NULL REFERENCES cities(id),
    name        VARCHAR(255) NOT NULL,
    description TEXT,
    image_url   VARCHAR(255),
    latitude    NUMERIC(9,6) NOT NULL,
    longitude   NUMERIC(9,6) NOT NULL,
    cuisine     VARCHAR(255) NOT NULL,
    price_level TEXT NOT NULL CHECK (price_level IN ('BUDGET', 'MID', 'PREMIUM')),
    rating_avg  NUMERIC(3,2) NOT NULL CHECK (rating_avg BETWEEN 0 AND 5),
    distance_km NUMERIC(7,2) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ
);

-- ------------------------------------------------------------- transport --
CREATE TABLE transport (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    city_id      UUID NOT NULL REFERENCES cities(id),
    name         VARCHAR(255) NOT NULL,
    description  TEXT,
    image_url    VARCHAR(255),
    latitude     NUMERIC(9,6) NOT NULL,
    longitude    NUMERIC(9,6) NOT NULL,
    mode         TEXT NOT NULL CHECK (mode IN ('TRAM', 'BUS', 'TRAIN', 'TAXI', 'WALK')),
    line_name    VARCHAR(255),
    from_area    VARCHAR(255) NOT NULL,
    to_area      VARCHAR(255) NOT NULL,
    price        NUMERIC(12,2) NOT NULL,
    duration_min INTEGER NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    updated_at   TIMESTAMPTZ
);

-- ---------------------------------------------------------------- places --
CREATE TABLE places (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    city_id     UUID NOT NULL REFERENCES cities(id),
    name        VARCHAR(255) NOT NULL,
    description TEXT,
    image_url   VARCHAR(255),
    latitude    NUMERIC(9,6) NOT NULL,
    longitude   NUMERIC(9,6) NOT NULL,
    type        TEXT NOT NULL CHECK (type IN ('ATTRACTION', 'FAN_ZONE', 'EVENT', 'STATION')),
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ
);
