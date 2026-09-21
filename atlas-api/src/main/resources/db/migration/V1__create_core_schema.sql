-- V1: core schema — users, roles, user_roles, cities, matches
-- Owner: M1 (backend lead). See docs/database.md.
--
-- Conventions (docs/database.md):
--   * snake_case, plural tables, singular columns
--   * UUID primary keys (gen_random_uuid(), built into PostgreSQL 13+)
--   * every table has created_at / updated_at TIMESTAMPTZ
--   * every FK column is indexed: idx_<table>_<column>
--   * enums are TEXT + CHECK, not PostgreSQL enum types

CREATE TABLE roles (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    name       VARCHAR(20) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_roles_name CHECK (name IN ('USER', 'ADMIN'))
);

CREATE TABLE users (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name  VARCHAR(80)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE user_roles (
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

-- The composite PK covers user_id lookups; role_id needs its own index.
CREATE INDEX idx_user_roles_role_id ON user_roles (role_id);

CREATE TABLE cities (
    id               UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    name             VARCHAR(160)     NOT NULL,
    slug             VARCHAR(120)     NOT NULL UNIQUE,
    stadium_name     VARCHAR(200)     NOT NULL,
    stadium_capacity INTEGER          NOT NULL,
    latitude         DOUBLE PRECISION NOT NULL,
    longitude        DOUBLE PRECISION NOT NULL,
    description      TEXT             NOT NULL,
    created_at       TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ      NOT NULL DEFAULT now()
);

CREATE TABLE matches (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    city_id    UUID        NOT NULL REFERENCES cities (id) ON DELETE CASCADE,
    match_code VARCHAR(20) NOT NULL UNIQUE,
    home_team  VARCHAR(120) NOT NULL,
    away_team  VARCHAR(120) NOT NULL,
    kickoff_at TIMESTAMPTZ NOT NULL,
    stage      VARCHAR(40) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_matches_teams CHECK (home_team <> away_team)
);

CREATE INDEX idx_matches_city_id ON matches (city_id);
CREATE INDEX idx_matches_city_id_kickoff_at ON matches (city_id, kickoff_at);
