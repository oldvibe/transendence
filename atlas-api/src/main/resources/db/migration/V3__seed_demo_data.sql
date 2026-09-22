-- V3: seed demo data — host cities + matches + catalog rows (owner: M3)
-- IDEMPOTENT by design: fixed UUIDs + ON CONFLICT (id) DO NOTHING — re-running
-- must change zero rows (gate: run twice → identical counts).
-- City coordinates are contract-frozen (docs/roadmap-m3-catalog.md T3.1).
-- Stadium names/capacities and all demo rows are illustrative, not contract-frozen.
--
-- Fixed UUID scheme (hex-legal, greppable, collision-free):
--   00000000-0000-4000-8000-<T><CC><NNNN>00000
--     T    = 1 city · 2 match · 3 hotel · 4 restaurant · 5 transport · 6 place
--     CC   = city number 01-06
--     NNNN = per-city item index
-- City order: 01 Casablanca · 02 Rabat · 03 Marrakech · 04 Fes · 05 Tangier · 06 Agadir
--
-- ⛔ Depends on V1 (M1): cities + matches tables with the documented columns.
--    City lat/lon per contract: Casablanca 33.5731/-7.5898 · Rabat 34.0209/-6.8416 ·
--    Marrakech 31.6295/-7.9811 · Fes 34.0331/-5.0003 · Tangier 35.7595/-5.8340 ·
--    Agadir 30.4278/-9.5981.

-- ----------------------------------------------------------------- cities --
INSERT INTO cities (id, name, slug, stadium_name, stadium_capacity, lat, lon, description, created_at, updated_at) VALUES
('00000000-0000-4000-8000-101000100000', 'Casablanca', 'casablanca', 'Grand Stade de Casablanca', 115000, 33.573100, -7.589800, 'Morocco''s largest city and economic capital — Atlantic corniche, Art Deco centre and the tournament''s biggest stadium.', now(), now()),
('00000000-0000-4000-8000-102000100000', 'Rabat',      'rabat',      'Prince Moulay Abdellah Stadium', 68700,  34.020900, -6.841600, 'The capital — administrative heart, Hassan Tower and easy tram links to match-day venues.', now(), now()),
('00000000-0000-4000-8000-103000100000', 'Marrakech',  'marrakech',  'Grand Stade de Marrakech', 45000,  31.629500, -7.981100, 'The red city — Jemaa el-Fnaa, medina souks and palm groves a short ride from the stadium.', now(), now()),
('00000000-0000-4000-8000-104000100000', 'Fes',        'fes',        'Stade de Fes', 45000,  34.033100, -5.000300, 'Home of the world''s oldest university — medieval medina, tanneries and intense match-day atmosphere.', now(), now()),
('00000000-0000-4000-8000-105000100000', 'Tangier',    'tangier',    'Ibn Battuta Stadium', 75000,  35.759500, -5.834000, 'Where the Mediterranean meets the Atlantic — port city, kasbah and the strait view from the terrace.', now(), now()),
('00000000-0000-4000-8000-106000100000', 'Agadir',     'agadir',     'Grand Stade d''Agadir', 45000,  30.427800, -9.598100, 'Resort capital of the south — wide bay, beach promenade and relaxed evening fan zones.', now(), now())
ON CONFLICT (id) DO NOTHING;

-- ---------------------------------------------------------------- matches --
-- 12 fixtures (2 per city); all 7 MatchStage values exercised for UI/testing.
-- match_code is UNIQUE (V1) — codes WC30-M01..M12 are stable natural keys,
-- but conflict target stays (id) per the seed contract.
INSERT INTO matches (id, city_id, match_code, home_team, away_team, kickoff_at, stage, created_at, updated_at) VALUES
-- Casablanca (01)
('00000000-0000-4000-8000-201000100000', '00000000-0000-4000-8000-101000100000', 'WC30-M01', 'Morocco',   'Netherlands', '2030-06-15 18:00:00+00', 'GROUP_STAGE', now(), now()),
('00000000-0000-4000-8000-201000200000', '00000000-0000-4000-8000-101000100000', 'WC30-M02', 'Argentina', 'France',      '2030-07-14 19:00:00+00', 'FINAL',       now(), now()),
-- Rabat (02)
('00000000-0000-4000-8000-202000100000', '00000000-0000-4000-8000-102000100000', 'WC30-M03', 'England',   'USA',         '2030-06-16 18:00:00+00', 'GROUP_STAGE', now(), now()),
('00000000-0000-4000-8000-202000200000', '00000000-0000-4000-8000-102000100000', 'WC30-M04', 'Spain',     'Morocco',     '2030-07-06 20:00:00+00', 'QUARTER_FINAL', now(), now()),
-- Marrakech (03)
('00000000-0000-4000-8000-203000100000', '00000000-0000-4000-8000-103000100000', 'WC30-M05', 'Brazil',    'Croatia',     '2030-06-17 19:00:00+00', 'GROUP_STAGE', now(), now()),
('00000000-0000-4000-8000-203000200000', '00000000-0000-4000-8000-103000100000', 'WC30-M06', 'Germany',   'Portugal',    '2030-07-02 20:00:00+00', 'ROUND_OF_16', now(), now()),
-- Fes (04)
('00000000-0000-4000-8000-204000100000', '00000000-0000-4000-8000-104000100000', 'WC30-M07', 'France',    'Senegal',     '2030-06-18 19:00:00+00', 'GROUP_STAGE', now(), now()),
('00000000-0000-4000-8000-204000200000', '00000000-0000-4000-8000-104000100000', 'WC30-M08', 'Uruguay',   'Japan',       '2030-06-28 18:00:00+00', 'ROUND_OF_32', now(), now()),
-- Tangier (05)
('00000000-0000-4000-8000-205000100000', '00000000-0000-4000-8000-105000100000', 'WC30-M09', 'Argentina', 'Nigeria',     '2030-06-19 18:00:00+00', 'GROUP_STAGE', now(), now()),
('00000000-0000-4000-8000-205000200000', '00000000-0000-4000-8000-105000100000', 'WC30-M10', 'Netherlands', 'England',   '2030-07-11 20:00:00+00', 'THIRD_PLACE', now(), now()),
-- Agadir (06)
('00000000-0000-4000-8000-206000100000', '00000000-0000-4000-8000-106000100000', 'WC30-M11', 'Belgium',   'Egypt',       '2030-06-20 18:00:00+00', 'GROUP_STAGE', now(), now()),
('00000000-0000-4000-8000-206000200000', '00000000-0000-4000-8000-106000100000', 'WC30-M12', 'Spain',     'Brazil',      '2030-07-10 20:00:00+00', 'SEMI_FINAL',  now(), now())
ON CONFLICT (id) DO NOTHING;
