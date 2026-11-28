-- V7: approved catalog-contract evolution.
--
-- This migration is intentionally additive.  Legacy match display-name columns
-- remain temporarily so existing rows and rollback investigations retain their
-- original source data; the API moves to typed team references in application
-- code.  No previous Flyway migration is edited.

-- ------------------------------------------------------------------- teams --
CREATE TABLE teams (
    id           UUID PRIMARY KEY,
    name         VARCHAR(255) NOT NULL,
    country_code CHAR(3) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ,
    CONSTRAINT uq_teams_country_code UNIQUE (country_code),
    CONSTRAINT ck_teams_country_code CHECK (country_code ~ '^[A-Z]{3}$')
);

INSERT INTO teams (id, name, country_code) VALUES
    ('00000000-0000-4000-8000-700000000001', 'Morocco', 'MAR'),
    ('00000000-0000-4000-8000-700000000002', 'Netherlands', 'NED'),
    ('00000000-0000-4000-8000-700000000003', 'Argentina', 'ARG'),
    ('00000000-0000-4000-8000-700000000004', 'France', 'FRA'),
    ('00000000-0000-4000-8000-700000000005', 'England', 'ENG'),
    ('00000000-0000-4000-8000-700000000006', 'United States', 'USA'),
    ('00000000-0000-4000-8000-700000000007', 'Spain', 'ESP'),
    ('00000000-0000-4000-8000-700000000008', 'Brazil', 'BRA'),
    ('00000000-0000-4000-8000-700000000009', 'Croatia', 'CRO'),
    ('00000000-0000-4000-8000-700000000010', 'Germany', 'GER'),
    ('00000000-0000-4000-8000-700000000011', 'Portugal', 'POR'),
    ('00000000-0000-4000-8000-700000000012', 'Senegal', 'SEN'),
    ('00000000-0000-4000-8000-700000000013', 'Uruguay', 'URU'),
    ('00000000-0000-4000-8000-700000000014', 'Japan', 'JPN'),
    ('00000000-0000-4000-8000-700000000015', 'Nigeria', 'NGA'),
    ('00000000-0000-4000-8000-700000000016', 'Belgium', 'BEL'),
    ('00000000-0000-4000-8000-700000000017', 'Egypt', 'EGY')
ON CONFLICT (id) DO NOTHING;

-- ----------------------------------------------------------------- cities --
ALTER TABLE cities ADD COLUMN image_url VARCHAR(255);

-- ---------------------------------------------------------------- matches --
ALTER TABLE matches
    ALTER COLUMN home_team DROP NOT NULL,
    ALTER COLUMN away_team DROP NOT NULL,
    ADD COLUMN home_team_id UUID REFERENCES teams(id),
    ADD COLUMN away_team_id UUID REFERENCES teams(id),
    ADD COLUMN group_code VARCHAR(1),
    ADD COLUMN status TEXT NOT NULL DEFAULT 'SCHEDULED',
    ADD COLUMN home_score INTEGER,
    ADD COLUMN away_score INTEGER,
    ADD CONSTRAINT ck_matches_group_code CHECK (group_code IS NULL OR group_code BETWEEN 'A' AND 'H'),
    ADD CONSTRAINT ck_matches_status CHECK (status IN ('SCHEDULED', 'ONGOING', 'COMPLETED', 'POSTPONED', 'CANCELLED')),
    ADD CONSTRAINT ck_matches_scores CHECK (
        (home_score IS NULL AND away_score IS NULL)
        OR (home_score >= 0 AND away_score >= 0)
    );

UPDATE matches m SET home_team_id = t.id FROM teams t WHERE t.name = m.home_team;
UPDATE matches m SET away_team_id = t.id FROM teams t WHERE t.name = m.away_team;
UPDATE matches SET group_code = CASE WHEN stage = 'GROUP_STAGE' THEN 'A' ELSE NULL END;

CREATE INDEX idx_matches_home_team_id ON matches(home_team_id);
CREATE INDEX idx_matches_away_team_id ON matches(away_team_id);

-- ---------------------------------------------------------------- hotels --
ALTER TABLE hotels
    ADD COLUMN rating_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN address VARCHAR(500),
    ADD COLUMN distance_to_transport_km NUMERIC(7,2),
    ADD CONSTRAINT ck_hotels_rating_count CHECK (rating_count >= 0),
    ADD CONSTRAINT ck_hotels_distance_to_transport CHECK (distance_to_transport_km IS NULL OR distance_to_transport_km >= 0);

UPDATE hotels SET address = name WHERE address IS NULL;
ALTER TABLE hotels
    ALTER COLUMN address SET NOT NULL,
    ALTER COLUMN rating_avg DROP NOT NULL;

-- ----------------------------------------------------------- restaurants --
ALTER TABLE restaurants
    ADD COLUMN rating_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN address VARCHAR(500),
    ADD CONSTRAINT ck_restaurants_rating_count CHECK (rating_count >= 0);

UPDATE restaurants SET address = name WHERE address IS NULL;
ALTER TABLE restaurants
    ALTER COLUMN address SET NOT NULL,
    ALTER COLUMN rating_avg DROP NOT NULL;

ALTER TABLE restaurants DROP CONSTRAINT restaurants_price_level_check;
UPDATE restaurants SET price_level = 'MODERATE' WHERE price_level = 'MID';
UPDATE restaurants
SET cuisine = CASE cuisine
    WHEN 'Moroccan' THEN 'MOROCCAN'
    WHEN 'Seafood' THEN 'SEAFOOD'
    WHEN 'Burgers' THEN 'FAST_FOOD'
    WHEN 'Cafe' THEN 'CAFE'
    ELSE 'INTERNATIONAL'
END;
ALTER TABLE restaurants
    ADD CONSTRAINT ck_restaurants_price_level CHECK (price_level IN ('BUDGET', 'MODERATE', 'PREMIUM')),
    ADD CONSTRAINT ck_restaurants_cuisine CHECK (cuisine IN ('MOROCCAN', 'MEDITERRANEAN', 'SEAFOOD', 'INTERNATIONAL', 'FAST_FOOD', 'CAFE'));

-- ------------------------------------------------------------- transport --
ALTER TABLE transport
    ALTER COLUMN price DROP NOT NULL,
    ALTER COLUMN latitude DROP NOT NULL,
    ALTER COLUMN longitude DROP NOT NULL;

ALTER TABLE transport DROP CONSTRAINT transport_mode_check;
UPDATE transport SET mode = 'WALKING' WHERE mode = 'WALK';
ALTER TABLE transport
    ADD CONSTRAINT ck_transport_mode CHECK (mode IN ('TRAM', 'BUS', 'TRAIN', 'TAXI', 'WALKING'));

-- ---------------------------------------------------------------- places --
ALTER TABLE places
    ADD COLUMN address VARCHAR(500),
    ADD COLUMN starts_at TIMESTAMPTZ,
    ADD COLUMN ends_at TIMESTAMPTZ,
    ADD CONSTRAINT ck_places_event_times CHECK (ends_at IS NULL OR starts_at IS NULL OR ends_at >= starts_at);
