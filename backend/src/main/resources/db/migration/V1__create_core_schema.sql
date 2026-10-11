-- =============================================================================
-- V1 — Core schema
-- Accounts, roles, host cities and the match calendar.
-- Flyway owns the schema; JPA only validates it (ddl-auto: validate), so every
-- column here must match the mapping in modules/{cities,matches}/entity.
--
-- Conventions (docs/database.md): UUID PKs, snake_case plural tables, enums as
-- TEXT + CHECK whitelist (never PostgreSQL enums), created_at/updated_at
-- TIMESTAMPTZ on every table, an index on every FK column.
-- =============================================================================

-- ------------------------------------------------------------------- roles --
create table roles (
    id   uuid primary key default gen_random_uuid(),
    name varchar(50) not null unique
);

-- ------------------------------------------------------------------- users --
create table users (
    id            uuid primary key default gen_random_uuid(),
    email         varchar(255),
    password_hash varchar(255),
    display_name  varchar(120),
    image         varchar(1024),
    is_anonymous  boolean not null default false,
    created_at    timestamptz not null,
    updated_at    timestamptz
);

-- Case-insensitive uniqueness, but multiple anonymous accounts stay allowed.
create unique index uq_users_email on users (lower(email)) where email is not null;

-- --------------------------------------------------------------- user_roles --
create table user_roles (
    user_id uuid not null references users (id) on delete cascade,
    role_id uuid not null references roles (id) on delete cascade,
    primary key (user_id, role_id)
);

create index idx_user_roles_role on user_roles (role_id);

-- ------------------------------------------------------------------ cities --
-- Columns consumed by modules/cities/entity/City.java (owner: M3).
create table cities (
    id               uuid primary key default gen_random_uuid(),
    name             varchar(255) not null,
    slug             varchar(255) not null,
    stadium_name     varchar(255),
    stadium_capacity integer,
    lat              numeric(9,6) not null,
    lon              numeric(9,6) not null,
    description      text,
    created_at       timestamptz not null,
    updated_at       timestamptz,
    constraint uq_cities_slug unique (slug)
);

create index idx_cities_name on cities (name);

-- ----------------------------------------------------------------- matches --
-- Columns consumed by modules/matches/entity/Match.java (owner: M3).
-- `stage` whitelist must mirror MatchStage (TEXT, add-only).
create table matches (
    id         uuid primary key default gen_random_uuid(),
    city_id    uuid not null references cities (id) on delete cascade,
    match_code varchar(255) not null,
    home_team  varchar(255) not null,
    away_team  varchar(255) not null,
    kickoff_at timestamptz not null,
    stage      text not null,
    created_at timestamptz not null,
    updated_at timestamptz,
    constraint uq_matches_code unique (match_code),
    constraint ck_matches_stage check (stage in (
        'GROUP_STAGE',
        'ROUND_OF_32',
        'ROUND_OF_16',
        'QUARTER_FINAL',
        'SEMI_FINAL',
        'THIRD_PLACE',
        'FINAL'))
);

create index idx_matches_city on matches (city_id);
create index idx_matches_kickoff on matches (kickoff_at);
