-- Later-phase catalog data: full teams, squads, goals, and match lineups.
-- Existing match list responses remain compact; these tables are used only by
-- the detail and team/squad reads.

ALTER TABLE teams
    ADD COLUMN official_name VARCHAR(255),
    ADD COLUMN nickname VARCHAR(255),
    ADD COLUMN manager VARCHAR(255);

UPDATE teams
SET official_name = name,
    manager = 'TBA'
WHERE official_name IS NULL OR manager IS NULL;

ALTER TABLE teams
    ALTER COLUMN official_name SET NOT NULL,
    ALTER COLUMN manager SET NOT NULL;

ALTER TABLE catalog_translations
    DROP CONSTRAINT catalog_translations_resource_type_check,
    ADD COLUMN official_name TEXT,
    ADD CONSTRAINT ck_catalog_translations_resource_type
        CHECK (resource_type IN ('CITY', 'HOTEL', 'RESTAURANT', 'PLACE', 'TRANSPORT', 'TEAM'));

CREATE TABLE players (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    team_id UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    jersey_number INTEGER NOT NULL,
    position TEXT NOT NULL,
    goals INTEGER NOT NULL DEFAULT 0,
    assists INTEGER NOT NULL DEFAULT 0,
    yellow_cards INTEGER NOT NULL DEFAULT 0,
    red_cards INTEGER NOT NULL DEFAULT 0,
    starts INTEGER NOT NULL DEFAULT 0,
    minutes_played INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ,
    CONSTRAINT uq_players_team_jersey UNIQUE (team_id, jersey_number),
    CONSTRAINT ck_players_jersey_number CHECK (jersey_number BETWEEN 1 AND 99),
    CONSTRAINT ck_players_position CHECK (position IN ('FORWARD', 'MIDFIELDER', 'DEFENDER', 'GOALKEEPER')),
    CONSTRAINT ck_players_stats_nonnegative CHECK (
        goals >= 0 AND assists >= 0 AND yellow_cards >= 0 AND red_cards >= 0
        AND starts >= 0 AND minutes_played >= 0)
);

CREATE INDEX idx_players_team ON players(team_id);

CREATE TABLE match_goals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id UUID NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    scorer_id UUID NOT NULL REFERENCES players(id),
    scoring_team_id UUID NOT NULL REFERENCES teams(id),
    assist_id UUID REFERENCES players(id),
    minute INTEGER NOT NULL,
    added_time INTEGER,
    type TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ,
    CONSTRAINT ck_match_goals_minute CHECK (minute BETWEEN 1 AND 130),
    CONSTRAINT ck_match_goals_added_time CHECK (added_time IS NULL OR added_time BETWEEN 1 AND 30),
    CONSTRAINT ck_match_goals_type CHECK (type IN ('NORMAL', 'PENALTY', 'OWN_GOAL', 'FREE_KICK'))
);

CREATE INDEX idx_match_goals_match ON match_goals(match_id);

CREATE TABLE match_lineups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id UUID NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    team_id UUID NOT NULL REFERENCES teams(id),
    captain_id UUID NOT NULL REFERENCES players(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ,
    CONSTRAINT uq_match_lineups_match_team UNIQUE (match_id, team_id)
);

CREATE INDEX idx_match_lineups_match ON match_lineups(match_id);

CREATE TABLE match_lineup_players (
    lineup_id UUID NOT NULL REFERENCES match_lineups(id) ON DELETE CASCADE,
    player_id UUID NOT NULL REFERENCES players(id),
    PRIMARY KEY (lineup_id, player_id)
);
