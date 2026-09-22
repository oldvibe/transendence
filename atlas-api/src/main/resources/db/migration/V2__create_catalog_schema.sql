-- =============================================================================
-- V2 — Catalog schema.
--
-- The discovery catalog itself (everything a fan can visit, eat at, stay in or
-- travel through) plus all fan-generated content: favourites, reviews, trips,
-- community channels, chat, discussions and moderation reports.
--
-- Depends on V1 for users, cities, stadiums and matches.
-- =============================================================================

-- ---------------------------------------------------------------------------
-- Discovery catalog
--
-- Hotels, restaurants, attractions, events, fan zones and stations share one
-- table because they are one concept in the product: somewhere a travelling fan
-- can go. `type` selects which of the optional columns are meaningful.
-- ---------------------------------------------------------------------------
CREATE TABLE places (
    id                     VARCHAR(36) PRIMARY KEY,
    city_id                VARCHAR(36) NOT NULL REFERENCES cities (id) ON DELETE CASCADE,
    type                   VARCHAR(20) NOT NULL,
    name                   VARCHAR(200) NOT NULL,
    description            TEXT NOT NULL,
    image                  TEXT NOT NULL,
    address                VARCHAR(300) NOT NULL,
    latitude               DOUBLE PRECISION NOT NULL,
    longitude              DOUBLE PRECISION NOT NULL,
    stars                  INTEGER,
    price_per_night        DOUBLE PRECISION,
    cuisine                VARCHAR(80),
    avg_meal_price         DOUBLE PRECISION,
    starts_at              BIGINT,
    rating                 DOUBLE PRECISION,
    review_count           INTEGER,
    distance_to_stadium_km DOUBLE PRECISION,
    distance_to_transit_km DOUBLE PRECISION,
    creation_time          BIGINT NOT NULL
);
CREATE INDEX ix_places_city ON places (city_id);
CREATE INDEX ix_places_type ON places (type);
CREATE INDEX ix_places_city_type ON places (city_id, type);
CREATE INDEX ix_places_rating ON places (rating DESC NULLS LAST);

CREATE TABLE quiz_questions (
    id            VARCHAR(36) PRIMARY KEY,
    order_index   INTEGER NOT NULL,
    category      VARCHAR(80) NOT NULL,
    prompt        TEXT NOT NULL,
    options       TEXT NOT NULL,
    correct_index INTEGER NOT NULL,
    fact          TEXT NOT NULL,
    context       VARCHAR(200),
    creation_time BIGINT NOT NULL
);
CREATE INDEX ix_quiz_questions_order ON quiz_questions (order_index);

-- ---------------------------------------------------------------------------
-- Favourites and reviews
-- ---------------------------------------------------------------------------
CREATE TABLE saved_places (
    id            VARCHAR(36) PRIMARY KEY,
    user_id       VARCHAR(36) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    place_id      VARCHAR(36) NOT NULL REFERENCES places (id) ON DELETE CASCADE,
    creation_time BIGINT NOT NULL
);
CREATE INDEX ix_saved_places_user ON saved_places (user_id);
CREATE INDEX ix_saved_places_place ON saved_places (place_id);
-- A place can only be saved once per user.
CREATE UNIQUE INDEX ux_saved_places_user_place ON saved_places (user_id, place_id);

CREATE TABLE reviews (
    id            VARCHAR(36) PRIMARY KEY,
    place_id      VARCHAR(36) NOT NULL REFERENCES places (id) ON DELETE CASCADE,
    user_id       VARCHAR(36) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    rating        INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    body          TEXT NOT NULL,
    creation_time BIGINT NOT NULL
);
CREATE INDEX ix_reviews_place ON reviews (place_id);
CREATE INDEX ix_reviews_user ON reviews (user_id);
-- One review per user per place: submitting again edits the existing review.
CREATE UNIQUE INDEX ux_reviews_user_place ON reviews (user_id, place_id);

-- ---------------------------------------------------------------------------
-- Trip planner
-- ---------------------------------------------------------------------------
CREATE TABLE trips (
    id            VARCHAR(36) PRIMARY KEY,
    user_id       VARCHAR(36) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    city_id       VARCHAR(36) NOT NULL REFERENCES cities (id) ON DELETE CASCADE,
    title         VARCHAR(200) NOT NULL,
    start_date    VARCHAR(10) NOT NULL,
    end_date      VARCHAR(10) NOT NULL,
    match_id      VARCHAR(36) REFERENCES matches (id) ON DELETE SET NULL,
    creation_time BIGINT NOT NULL
);
CREATE INDEX ix_trips_user ON trips (user_id);
CREATE INDEX ix_trips_city ON trips (city_id);
CREATE INDEX ix_trips_match ON trips (match_id);

CREATE TABLE trip_items (
    id            VARCHAR(36) PRIMARY KEY,
    trip_id       VARCHAR(36) NOT NULL REFERENCES trips (id) ON DELETE CASCADE,
    day           VARCHAR(10) NOT NULL,
    item_time     VARCHAR(5),
    order_index   INTEGER NOT NULL,
    kind          VARCHAR(20) NOT NULL,
    place_id      VARCHAR(36) REFERENCES places (id) ON DELETE SET NULL,
    match_id      VARCHAR(36) REFERENCES matches (id) ON DELETE SET NULL,
    title         VARCHAR(200),
    notes         TEXT,
    creation_time BIGINT NOT NULL
);
CREATE INDEX ix_trip_items_trip ON trip_items (trip_id);
CREATE INDEX ix_trip_items_trip_day ON trip_items (trip_id, day, order_index);

-- ---------------------------------------------------------------------------
-- Community and chat
-- ---------------------------------------------------------------------------
CREATE TABLE channels (
    id            VARCHAR(36) PRIMARY KEY,
    slug          VARCHAR(160) NOT NULL,
    name          VARCHAR(120) NOT NULL,
    description   TEXT NOT NULL,
    kind          VARCHAR(20) NOT NULL,
    topic         VARCHAR(40) NOT NULL,
    city_id       VARCHAR(36) REFERENCES cities (id) ON DELETE CASCADE,
    match_id      VARCHAR(36) REFERENCES matches (id) ON DELETE CASCADE,
    member_count  INTEGER NOT NULL DEFAULT 0,
    creation_time BIGINT NOT NULL
);
CREATE UNIQUE INDEX ux_channels_slug ON channels (slug);
CREATE INDEX ix_channels_city ON channels (city_id);
CREATE INDEX ix_channels_kind ON channels (kind);

CREATE TABLE channel_members (
    id            VARCHAR(36) PRIMARY KEY,
    channel_id    VARCHAR(36) NOT NULL REFERENCES channels (id) ON DELETE CASCADE,
    user_id       VARCHAR(36) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    creation_time BIGINT NOT NULL
);
CREATE INDEX ix_channel_members_channel ON channel_members (channel_id);
CREATE INDEX ix_channel_members_user ON channel_members (user_id);
CREATE UNIQUE INDEX ux_channel_members_user_channel ON channel_members (user_id, channel_id);

CREATE TABLE messages (
    id            VARCHAR(36) PRIMARY KEY,
    channel_id    VARCHAR(36) NOT NULL REFERENCES channels (id) ON DELETE CASCADE,
    -- Null once an account is deleted; author_name preserves the label shown.
    user_id       VARCHAR(36) REFERENCES users (id) ON DELETE SET NULL,
    author_name   VARCHAR(120),
    body          TEXT NOT NULL,
    creation_time BIGINT NOT NULL
);
CREATE INDEX ix_messages_channel ON messages (channel_id, creation_time DESC);

CREATE TABLE discussions (
    id            VARCHAR(36) PRIMARY KEY,
    channel_id    VARCHAR(36) NOT NULL REFERENCES channels (id) ON DELETE CASCADE,
    user_id       VARCHAR(36) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title         VARCHAR(200) NOT NULL,
    body          TEXT NOT NULL,
    reply_count   INTEGER NOT NULL DEFAULT 0,
    creation_time BIGINT NOT NULL
);
CREATE INDEX ix_discussions_channel ON discussions (channel_id, creation_time DESC);

CREATE TABLE discussion_replies (
    id            VARCHAR(36) PRIMARY KEY,
    discussion_id VARCHAR(36) NOT NULL REFERENCES discussions (id) ON DELETE CASCADE,
    user_id       VARCHAR(36) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    body          TEXT NOT NULL,
    creation_time BIGINT NOT NULL
);
CREATE INDEX ix_discussion_replies_discussion ON discussion_replies (discussion_id, creation_time);

-- ---------------------------------------------------------------------------
-- Reactions and moderation
-- ---------------------------------------------------------------------------
CREATE TABLE post_reactions (
    id            VARCHAR(36) PRIMARY KEY,
    target_type   VARCHAR(20) NOT NULL,
    target_id     VARCHAR(36) NOT NULL,
    user_id       VARCHAR(36) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    emoji         VARCHAR(16) NOT NULL,
    creation_time BIGINT NOT NULL
);
CREATE INDEX ix_post_reactions_target ON post_reactions (target_id);
CREATE UNIQUE INDEX ux_post_reactions_user_target ON post_reactions (user_id, target_id, emoji);

CREATE TABLE reports (
    id            VARCHAR(36) PRIMARY KEY,
    target_type   VARCHAR(20) NOT NULL,
    target_id     VARCHAR(36) NOT NULL,
    reporter_id   VARCHAR(36) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reason        TEXT NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'open',
    creation_time BIGINT NOT NULL
);
CREATE INDEX ix_reports_reporter ON reports (reporter_id);
CREATE INDEX ix_reports_target ON reports (target_id);
CREATE INDEX ix_reports_status ON reports (status, creation_time DESC);
