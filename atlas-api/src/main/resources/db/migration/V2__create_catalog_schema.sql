-- V2: catalog schema — hotels, restaurants, transport, places
-- Owner: M3 (backend catalog). See docs/database.md.
--
-- Conventions: TEXT + CHECK for enums, NUMERIC precisions as documented
-- (money NUMERIC(10,2), ratings NUMERIC(3,2), distances NUMERIC(5,1)),
-- an index on every city_id FK and on (city_id, rating_avg) for hotels/restaurants.

CREATE TABLE hotels (
    id              UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    city_id         UUID             NOT NULL REFERENCES cities (id) ON DELETE CASCADE,
    name            VARCHAR(200)     NOT NULL,
    type            VARCHAR(20)      NOT NULL,
    stars           INTEGER          NOT NULL,
    price_per_night NUMERIC(10, 2)   NOT NULL,
    rating_avg      NUMERIC(3, 2)    NOT NULL DEFAULT 0,
    distance_km     NUMERIC(5, 1)    NOT NULL,
    latitude        DOUBLE PRECISION NOT NULL,
    longitude       DOUBLE PRECISION NOT NULL,
    created_at      TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT chk_hotels_type  CHECK (type IN ('HOTEL', 'RIAD', 'APARTMENT', 'HOSTEL')),
    CONSTRAINT chk_hotels_stars CHECK (stars BETWEEN 1 AND 5),
    CONSTRAINT chk_hotels_rating CHECK (rating_avg BETWEEN 0 AND 5)
);

CREATE INDEX idx_hotels_city_id ON hotels (city_id);
CREATE INDEX idx_hotels_city_id_rating_avg ON hotels (city_id, rating_avg);

CREATE TABLE restaurants (
    id          UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    city_id     UUID             NOT NULL REFERENCES cities (id) ON DELETE CASCADE,
    name        VARCHAR(200)     NOT NULL,
    cuisine     VARCHAR(80)      NOT NULL,
    price_level VARCHAR(20)      NOT NULL,
    rating_avg  NUMERIC(3, 2)    NOT NULL DEFAULT 0,
    distance_km NUMERIC(5, 1)    NOT NULL,
    latitude    DOUBLE PRECISION NOT NULL,
    longitude   DOUBLE PRECISION NOT NULL,
    created_at  TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT chk_restaurants_price_level CHECK (price_level IN ('BUDGET', 'MID', 'PREMIUM')),
    CONSTRAINT chk_restaurants_rating      CHECK (rating_avg BETWEEN 0 AND 5)
);

CREATE INDEX idx_restaurants_city_id ON restaurants (city_id);
CREATE INDEX idx_restaurants_city_id_rating_avg ON restaurants (city_id, rating_avg);

CREATE TABLE transport (
    id           UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    city_id      UUID           NOT NULL REFERENCES cities (id) ON DELETE CASCADE,
    mode         VARCHAR(20)    NOT NULL,
    line_name    VARCHAR(120)   NOT NULL,
    from_area    VARCHAR(160)   NOT NULL,
    to_area      VARCHAR(160)   NOT NULL,
    price        NUMERIC(10, 2) NOT NULL,
    duration_min INTEGER        NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT chk_transport_mode CHECK (mode IN ('TRAM', 'BUS', 'TRAIN', 'TAXI', 'WALK')),
    CONSTRAINT chk_transport_duration CHECK (duration_min > 0)
);

CREATE INDEX idx_transport_city_id ON transport (city_id);

CREATE TABLE places (
    id          UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    city_id     UUID             NOT NULL REFERENCES cities (id) ON DELETE CASCADE,
    type        VARCHAR(20)      NOT NULL,
    name        VARCHAR(200)     NOT NULL,
    description TEXT             NOT NULL,
    latitude    DOUBLE PRECISION NOT NULL,
    longitude   DOUBLE PRECISION NOT NULL,
    created_at  TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT chk_places_type CHECK (type IN ('ATTRACTION', 'FAN_ZONE', 'EVENT', 'STATION'))
);

CREATE INDEX idx_places_city_id ON places (city_id);
CREATE INDEX idx_places_type ON places (type);
