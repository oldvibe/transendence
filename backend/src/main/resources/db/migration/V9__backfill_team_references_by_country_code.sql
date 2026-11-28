-- V9: Some legacy fixtures use a short team label (for example USA) while
-- the canonical team name is "United States". Resolve both canonical names
-- and FIFA country codes so every known seeded side has a TeamSummary.
UPDATE matches m
SET home_team_id = t.id
FROM teams t
WHERE m.home_team_id IS NULL
  AND (m.home_team = t.name OR m.home_team = t.country_code);

UPDATE matches m
SET away_team_id = t.id
FROM teams t
WHERE m.away_team_id IS NULL
  AND (m.away_team = t.name OR m.away_team = t.country_code);
