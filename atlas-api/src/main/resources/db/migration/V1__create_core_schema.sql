-- ============================================================
-- V1 — Core schema
-- users, roles, user_roles, cities, matches
-- ============================================================

CREATE TABLE users (
    id                      VARCHAR(36) PRIMARY KEY,
    name                    VARCHAR(80),
    email                   VARCHAR(255),
    password_hash           VARCHAR(255),
    image                   VARCHAR(1024),
    email_verification_time BIGINT,
    is_anonymous            BOOLEAN NOT NULL DEFAULT FALSE,
    origin_city_slug        VARCHAR(120),
    favorite_teams          TEXT NOT NULL DEFAULT '[]',
    interested_match_ids    TEXT NOT NULL DEFAULT '[]',
    onboarded_at            BIGINT,
    quiz_score              INTEGER,
    quiz_total              INTEGER,
    quiz_played_at          BIGINT,
    creation_time           BIGINT NOT NULL
);

CREATE UNIQUE INDEX ux_users_email
    ON users (email)
    WHERE email IS NOT NULL;


CREATE TABLE roles (
    id          VARCHAR(36) PRIMARY KEY,
    name        VARCHAR(50) NOT NULL UNIQUE
);


CREATE TABLE user_roles (
    user_id     VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id     VARCHAR(36) NOT NULL REFERENCES roles(id) ON DELETE CASCADE,

    PRIMARY KEY (user_id, role_id)
);


CREATE TABLE cities (
    id            VARCHAR(36) PRIMARY KEY,
    slug          VARCHAR(120) NOT NULL,
    name          VARCHAR(160) NOT NULL,
    country       VARCHAR(120) NOT NULL,
    description   TEXT NOT NULL,
    latitude      DOUBLE PRECISION NOT NULL,
    longitude     DOUBLE PRECISION NOT NULL,
    image         TEXT NOT NULL,
    creation_time BIGINT NOT NULL
);

CREATE UNIQUE INDEX ux_cities_slug
    ON cities (slug);

CREATE INDEX ix_cities_name
    ON cities (name);


CREATE TABLE matches (
    id            VARCHAR(36) PRIMARY KEY,
    team_a        VARCHAR(120) NOT NULL,
    team_b        VARCHAR(120) NOT NULL,
    date_time     BIGINT NOT NULL,
    stadium_id    VARCHAR(36),
    city_id       VARCHAR(36) NOT NULL REFERENCES cities(id) ON DELETE CASCADE,
    status        VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    creation_time BIGINT NOT NULL
);

CREATE INDEX ix_matches_city
    ON matches (city_id);

CREATE INDEX ix_matches_kickoff
    ON matches (date_time);