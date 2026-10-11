-- V3: seed demo data — roles + host cities + matches + catalog rows (owner: M3)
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
-- Role ids use the same scheme with T=0 (00000000-0000-4000-8000-1000000000NN).
-- City order: 01 Casablanca · 02 Rabat · 03 Marrakech · 04 Fes · 05 Tangier · 06 Agadir
-- City lat/lon per contract: Casablanca 33.5731/-7.5898 · Rabat 34.0209/-6.8416 ·
--    Marrakech 31.6295/-7.9811 · Fes 34.0331/-5.0003 · Tangier 35.7595/-5.8340 ·
--    Agadir 30.4278/-9.5981.

-- ------------------------------------------------------------------ roles --
-- Reference rows consumed by the auth module (users.user_roles → roles.id).
INSERT INTO roles (id, name) VALUES
('00000000-0000-4000-8000-100000000001', 'USER'),
('00000000-0000-4000-8000-100000000002', 'ADMIN')
ON CONFLICT (id) DO NOTHING;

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

-- ----------------------------------------------------------------- hotels --
-- 5 per city (30). stars NULL for apartments (unrated); distance_km = to the
-- city's PRIMARY stadium. Prices in MAD.
INSERT INTO hotels (id, city_id, name, description, image_url, latitude, longitude, type, stars, price_per_night, rating_avg, distance_km, created_at, updated_at) VALUES
-- Casablanca (01)
('00000000-0000-4000-8000-310001000000', '00000000-0000-4000-8000-101000100000', 'Hotel Atlas Al Manzah', 'Modern 4-star near the corniche.', NULL, 33.585200, -7.601200, 'HOTEL', 4, 950.00, 4.40, 2.10, now(), now()),
('00000000-0000-4000-8000-310002000000', '00000000-0000-4000-8000-101000100000', 'Riad Dar Oum', 'Family-run riad in the Habous quarter.', NULL, 33.561400, -7.578900, 'RIAD', 5, 1850.00, 4.70, 3.40, now(), now()),
('00000000-0000-4000-8000-310003000000', '00000000-0000-4000-8000-101000100000', 'Casa Marina Suites', 'Serviced apartments by the marina.', NULL, 33.594100, -7.612300, 'APARTMENT', NULL, 780.00, 4.20, 1.80, now(), now()),
('00000000-0000-4000-8000-310004000000', '00000000-0000-4000-8000-101000100000', 'Anfa Backpackers', 'Social hostel for traveling fans.', NULL, 33.568700, -7.634100, 'HOSTEL', 2, 260.00, 3.90, 4.60, now(), now()),
('00000000-0000-4000-8000-310005000000', '00000000-0000-4000-8000-101000100000', 'Grand Hotel Casablanca', 'Five-star landmark facing the stadium esplanade.', NULL, 33.579800, -7.590200, 'HOTEL', 5, 2400.00, 4.80, 0.90, now(), now()),
-- Rabat (02)
('00000000-0000-4000-8000-320001000000', '00000000-0000-4000-8000-102000100000', 'Hotel Rabat Serail', 'Quiet hotel close to the Agdal tram stop.', NULL, 34.028900, -6.836100, 'HOTEL', 4, 820.00, 4.30, 2.40, now(), now()),
('00000000-0000-4000-8000-320002000000', '00000000-0000-4000-8000-102000100000', 'Riad Kalaa', 'Restored riad in the Kasbah of the Udayas.', NULL, 34.026000, -6.839800, 'RIAD', 5, 1650.00, 4.70, 1.10, now(), now()),
('00000000-0000-4000-8000-320003000000', '00000000-0000-4000-8000-102000100000', 'Agdal Comfort Apartments', 'Self-catering flats in the Agdal district.', NULL, 34.009300, -6.845900, 'APARTMENT', NULL, 690.00, 4.10, 3.20, now(), now()),
('00000000-0000-4000-8000-320004000000', '00000000-0000-4000-8000-102000100000', 'Rabat Youth House', 'Budget beds a tram ride from the stadium.', NULL, 34.034600, -6.857000, 'HOSTEL', 2, 240.00, 3.80, 5.10, now(), now()),
('00000000-0000-4000-8000-320005000000', '00000000-0000-4000-8000-102000100000', 'Hotel La Tour Hassan Palace', 'Palace hotel with gardens and pool.', NULL, 34.018600, -6.833700, 'HOTEL', 5, 2100.00, 4.60, 4.80, now(), now()),
-- Marrakech (03)
('00000000-0000-4000-8000-330001000000', '00000000-0000-4000-8000-103000100000', 'Hotel La Kasbah', 'Courtyard hotel on the Hivernage side.', NULL, 31.633400, -7.989200, 'HOTEL', 4, 880.00, 4.20, 3.60, now(), now()),
('00000000-0000-4000-8000-330002000000', '00000000-0000-4000-8000-103000100000', 'Riad Yasmine', 'Boutique riad steps from Jemaa el-Fnaa.', NULL, 31.631500, -7.986700, 'RIAD', 5, 1900.00, 4.80, 1.40, now(), now()),
('00000000-0000-4000-8000-330003000000', '00000000-0000-4000-8000-103000100000', 'Medina Loft Apartments', 'Rooftop lofts inside the medina walls.', NULL, 31.624100, -7.975800, 'APARTMENT', NULL, 720.00, 4.00, 2.20, now(), now()),
('00000000-0000-4000-8000-330004000000', '00000000-0000-4000-8000-103000100000', 'Atlas Backpackers House', 'Cheap dorms near the bus hub.', NULL, 31.621300, -7.993600, 'HOSTEL', 2, 230.00, 3.70, 4.90, now(), now()),
('00000000-0000-4000-8000-330005000000', '00000000-0000-4000-8000-103000100000', 'Palm Garden Resort', 'Resort among the Palmeraie groves.', NULL, 31.640600, -8.002100, 'HOTEL', 5, 2350.00, 4.70, 6.80, now(), now()),
-- Fes (04)
('00000000-0000-4000-8000-340001000000', '00000000-0000-4000-8000-104000100000', 'Palais Faraj', 'Panoramic palace above the medina.', NULL, 34.040900, -4.992100, 'HOTEL', 5, 2200.00, 4.70, 2.10, now(), now()),
('00000000-0000-4000-8000-340002000000', '00000000-0000-4000-8000-104000100000', 'Riad Le Calife', 'Elegant riad near Bab Boujloud.', NULL, 34.035600, -5.003100, 'RIAD', 4, 1450.00, 4.50, 0.90, now(), now()),
('00000000-0000-4000-8000-340003000000', '00000000-0000-4000-8000-104000100000', 'Fes Medina Apartments', 'Restored houses inside the medina.', NULL, 34.029800, -4.988400, 'APARTMENT', NULL, 640.00, 4.00, 1.70, now(), now()),
('00000000-0000-4000-8000-340004000000', '00000000-0000-4000-8000-104000100000', 'Bab Boujloud Hostel', 'Simple beds by the blue gate.', NULL, 34.035900, -5.009700, 'HOSTEL', 2, 210.00, 3.80, 1.20, now(), now()),
('00000000-0000-4000-8000-340005000000', '00000000-0000-4000-8000-104000100000', 'Hotel Zalagh Parc', 'Business hotel by the exhibition park.', NULL, 34.023100, -4.986300, 'HOTEL', 4, 830.00, 4.20, 4.30, now(), now()),
-- Tangier (05)
('00000000-0000-4000-8000-350001000000', '00000000-0000-4000-8000-105000100000', 'Hotel Continental', 'Historic inn overlooking the port.', NULL, 35.766000, -5.824100, 'HOTEL', 4, 900.00, 4.30, 3.80, now(), now()),
('00000000-0000-4000-8000-350002000000', '00000000-0000-4000-8000-105000100000', 'Riad Dar Tanjong', 'Whitewashed riad in the Kasbah.', NULL, 35.789200, -5.813400, 'RIAD', 4, 1300.00, 4.40, 2.30, now(), now()),
('00000000-0000-4000-8000-350003000000', '00000000-0000-4000-8000-105000100000', 'Malabata Marina Apartments', 'Seafront flats at Malabata.', NULL, 35.748700, -5.812300, 'APARTMENT', NULL, 810.00, 4.20, 5.20, now(), now()),
('00000000-0000-4000-8000-350004000000', '00000000-0000-4000-8000-105000100000', 'Kasbah Hostel', 'Low-cost stays inside the old town.', NULL, 35.724800, -5.820300, 'HOSTEL', 2, 220.00, 3.90, 2.90, now(), now()),
('00000000-0000-4000-8000-350005000000', '00000000-0000-4000-8000-105000100000', 'Grand Hotel de Tanger', 'Classic grand hotel near the boulevard.', NULL, 35.772900, -5.794700, 'HOTEL', 5, 1950.00, 4.60, 4.10, now(), now()),
-- Agadir (06)
('00000000-0000-4000-8000-360001000000', '00000000-0000-4000-8000-106000100000', 'Bay Palace Hotel', 'Beachfront resort on the bay.', NULL, 30.416500, -9.597400, 'HOTEL', 5, 1800.00, 4.60, 6.40, now(), now()),
('00000000-0000-4000-8000-360002000000', '00000000-0000-4000-8000-106000100000', 'Riad Villa Blanche', 'Peaceful riad off the promenade.', NULL, 30.433200, -9.589200, 'RIAD', 4, 1250.00, 4.50, 3.10, now(), now()),
('00000000-0000-4000-8000-360003000000', '00000000-0000-4000-8000-106000100000', 'Founty Beach Apartments', 'Holiday flats in the Founty quarter.', NULL, 30.410300, -9.596100, 'APARTMENT', NULL, 760.00, 4.20, 5.60, now(), now()),
('00000000-0000-4000-8000-360004000000', '00000000-0000-4000-8000-106000100000', 'Surf House Hostel', 'Backpacker favourite near the surf breaks.', NULL, 30.423600, -9.585300, 'HOSTEL', 2, 190.00, 3.80, 7.20, now(), now()),
('00000000-0000-4000-8000-360005000000', '00000000-0000-4000-8000-106000100000', 'Atlantic View Hotel', 'Simple 3-star by the beach road.', NULL, 30.429100, -9.608900, 'HOTEL', 3, 520.00, 3.90, 4.80, now(), now())
ON CONFLICT (id) DO NOTHING;

-- ------------------------------------------------------------ restaurants --
-- 5 per city (30); cuisine and price_level varied for filter testing.
INSERT INTO restaurants (id, city_id, name, description, image_url, latitude, longitude, cuisine, price_level, rating_avg, distance_km, created_at, updated_at) VALUES
-- Casablanca (01)
('00000000-0000-4000-8000-410001000000', '00000000-0000-4000-8000-101000100000', 'Dar Dada', 'Home-style Moroccan tagines.', NULL, 33.589100, -7.603100, 'Moroccan', 'MID', 4.50, 2.30, now(), now()),
('00000000-0000-4000-8000-410002000000', '00000000-0000-4000-8000-101000100000', 'Le Cabestan', 'Seafood terrace over the Atlantic.', NULL, 33.573300, -7.618500, 'Seafood', 'PREMIUM', 4.60, 1.20, now(), now()),
('00000000-0000-4000-8000-410003000000', '00000000-0000-4000-8000-101000100000', 'Snack Rachidi', 'Legendary cheap sandwich spot.', NULL, 33.576100, -7.584200, 'Moroccan', 'BUDGET', 4.10, 0.80, now(), now()),
('00000000-0000-4000-8000-410004000000', '00000000-0000-4000-8000-101000100000', 'Al Mounia', 'Classic art-deco Moroccan dining.', NULL, 33.559400, -7.581100, 'Moroccan', 'PREMIUM', 4.40, 1.70, now(), now()),
('00000000-0000-4000-8000-410005000000', '00000000-0000-4000-8000-101000100000', 'La Bavaroise', 'French bistro in the centre.', NULL, 33.595700, -7.632900, 'French', 'MID', 4.00, 2.90, now(), now()),
-- Rabat (02)
('00000000-0000-4000-8000-420001000000', '00000000-0000-4000-8000-102000100000', 'Dar Zaki', 'Trusted tagine house near the medina.', NULL, 34.028100, -6.838300, 'Moroccan', 'MID', 4.40, 1.90, now(), now()),
('00000000-0000-4000-8000-420002000000', '00000000-0000-4000-8000-102000100000', 'Le Petit Comptoir', 'Small French plates and wine-free pairings.', NULL, 34.015500, -6.849100, 'French', 'PREMIUM', 4.50, 2.60, now(), now()),
('00000000-0000-4000-8000-420003000000', '00000000-0000-4000-8000-102000100000', 'Snack Al Baraka', 'Quick brochettes for match-day budgets.', NULL, 34.025000, -6.835600, 'Moroccan', 'BUDGET', 3.90, 0.90, now(), now()),
('00000000-0000-4000-8000-420004000000', '00000000-0000-4000-8000-102000100000', 'Yamal Al Sham', 'Syrian mezze and grills.', NULL, 34.006700, -6.842500, 'Syrian', 'MID', 4.30, 2.10, now(), now()),
('00000000-0000-4000-8000-420005000000', '00000000-0000-4000-8000-102000100000', 'Dinar Burger', 'Late-night burgers after the match.', NULL, 34.033000, -6.861400, 'Burgers', 'BUDGET', 3.80, 3.40, now(), now()),
-- Marrakech (03)
('00000000-0000-4000-8000-430001000000', '00000000-0000-4000-8000-103000100000', 'Dar Yacout', 'Palace-scale Moroccan feasts.', NULL, 31.627300, -7.988400, 'Moroccan', 'PREMIUM', 4.70, 1.80, now(), now()),
('00000000-0000-4000-8000-430002000000', '00000000-0000-4000-8000-103000100000', 'Cafe Clock', 'Camel burgers and Gnawa music.', NULL, 31.629100, -7.984400, 'Moroccan', 'MID', 4.30, 1.10, now(), now()),
('00000000-0000-4000-8000-430003000000', '00000000-0000-4000-8000-103000100000', 'Snack Zitoun', 'Street stall quality, market prices.', NULL, 31.631700, -7.978900, 'Moroccan', 'BUDGET', 3.90, 0.60, now(), now()),
('00000000-0000-4000-8000-430004000000', '00000000-0000-4000-8000-103000100000', 'Le Tanjia', 'Rooftop dining above the square.', NULL, 31.625200, -7.992100, 'Moroccan', 'PREMIUM', 4.20, 1.50, now(), now()),
('00000000-0000-4000-8000-430005000000', '00000000-0000-4000-8000-103000100000', 'Mamma Roma', 'Wood-fired pizza away from the crowds.', NULL, 31.618600, -7.980300, 'Italian', 'MID', 4.00, 2.40, now(), now()),
-- Fes (04)
('00000000-0000-4000-8000-440001000000', '00000000-0000-4000-8000-104000100000', 'Dar Roumana', 'Rooftop dinners over the tanneries.', NULL, 34.036400, -5.001800, 'Moroccan', 'PREMIUM', 4.60, 0.80, now(), now()),
('00000000-0000-4000-8000-440002000000', '00000000-0000-4000-8000-104000100000', 'Cafe Nur', 'Modern cafe with medina views.', NULL, 34.032700, -4.997500, 'Moroccan', 'MID', 4.20, 1.00, now(), now()),
('00000000-0000-4000-8000-440003000000', '00000000-0000-4000-8000-104000100000', 'Snack Batha', 'Fill up near Place Batha for pocket change.', NULL, 34.039100, -4.995300, 'Moroccan', 'BUDGET', 3.80, 0.70, now(), now()),
('00000000-0000-4000-8000-440004000000', '00000000-0000-4000-8000-104000100000', 'Ruined Garden', 'Garden tables, slow-cooked classics.', NULL, 34.030200, -5.007200, 'Moroccan', 'MID', 4.50, 1.30, now(), now()),
('00000000-0000-4000-8000-440005000000', '00000000-0000-4000-8000-104000100000', 'Villa Merveille', 'Italian comfort food in the new town.', NULL, 34.024600, -4.999100, 'Italian', 'MID', 4.10, 2.60, now(), now()),
-- Tangier (05)
('00000000-0000-4000-8000-450001000000', '00000000-0000-4000-8000-105000100000', 'Le Saveur du Poisson', 'Tiny fish counter, big reputation.', NULL, 35.776100, -5.815000, 'Seafood', 'PREMIUM', 4.60, 1.90, now(), now()),
('00000000-0000-4000-8000-450002000000', '00000000-0000-4000-8000-105000100000', 'Casa Garcia', 'Spanish tapas by the beach.', NULL, 35.756700, -5.847300, 'Spanish', 'MID', 4.20, 2.40, now(), now()),
('00000000-0000-4000-8000-450003000000', '00000000-0000-4000-8000-105000100000', 'Snack Port', 'Harbour-side fried sardines.', NULL, 35.765200, -5.825900, 'Seafood', 'BUDGET', 3.80, 1.10, now(), now()),
('00000000-0000-4000-8000-450004000000', '00000000-0000-4000-8000-105000100000', 'Dar Naji', 'Neighbourhood Moroccan favourite.', NULL, 35.752900, -5.829400, 'Moroccan', 'MID', 4.40, 2.80, now(), now()),
('00000000-0000-4000-8000-450005000000', '00000000-0000-4000-8000-105000100000', 'El Tangerino', 'Paella nights with strait views.', NULL, 35.742400, -5.837100, 'Spanish', 'PREMIUM', 4.30, 3.50, now(), now()),
-- Agadir (06)
('00000000-0000-4000-8000-460001000000', '00000000-0000-4000-8000-106000100000', 'Le Dome', 'Grilled catch of the day.', NULL, 30.420300, -9.595100, 'Seafood', 'PREMIUM', 4.50, 2.60, now(), now()),
('00000000-0000-4000-8000-460002000000', '00000000-0000-4000-8000-106000100000', 'La Cuillere a Pot', 'Slow-cooked Moroccan stews.', NULL, 30.426700, -9.601300, 'Moroccan', 'MID', 4.20, 1.90, now(), now()),
('00000000-0000-4000-8000-460003000000', '00000000-0000-4000-8000-106000100000', 'Snack Talborjt', 'Old-town lunches for a few dirhams.', NULL, 30.419400, -9.588700, 'Moroccan', 'BUDGET', 3.90, 1.30, now(), now()),
('00000000-0000-4000-8000-460004000000', '00000000-0000-4000-8000-106000100000', 'Le Yacht Club', 'Marina dinners after the match.', NULL, 30.431900, -9.592500, 'Seafood', 'PREMIUM', 4.30, 3.80, now(), now()),
('00000000-0000-4000-8000-460005000000', '00000000-0000-4000-8000-106000100000', 'Burger Bay', 'Post-match burgers on the promenade.', NULL, 30.414700, -9.603700, 'Burgers', 'BUDGET', 3.70, 4.20, now(), now())
ON CONFLICT (id) DO NOTHING;

-- -------------------------------------------------------------- transport --
-- 3 per city (18); all 5 modes used, WALK price = 0.
INSERT INTO transport (id, city_id, name, description, image_url, latitude, longitude, mode, line_name, from_area, to_area, price, duration_min, created_at, updated_at) VALUES
('00000000-0000-4000-8000-510001000000', '00000000-0000-4000-8000-101000100000', 'Casablanca Tramway T1', 'Direct tram spine to the stadium.', NULL, 33.573900, -7.590500, 'TRAM', 'T1', 'City Centre', 'Grand Stade', 25.00, 18, now(), now()),
('00000000-0000-4000-8000-510002000000', '00000000-0000-4000-8000-101000100000', 'Bus 900 Stadium Express', 'Limited-stop airport-side express.', NULL, 33.570200, -7.596400, 'BUS', '900', 'Anfa', 'Grand Stade', 20.00, 25, now(), now()),
('00000000-0000-4000-8000-510003000000', '00000000-0000-4000-8000-101000100000', 'Petit taxi Casablanca', 'Metered red taxis, ask for the meter.', NULL, 33.575700, -7.587100, 'TAXI', NULL, 'Anywhere in city', 'Stadium area', 90.00, 20, now(), now()),
('00000000-0000-4000-8000-520001000000', '00000000-0000-4000-8000-102000100000', 'Rabat-Sale Tramway T2', 'Trams across the river to the venue side.', NULL, 34.020400, -6.839700, 'TRAM', 'T2', 'Medina', 'Stadium loop', 25.00, 15, now(), now()),
('00000000-0000-4000-8000-520002000000', '00000000-0000-4000-8000-102000100000', 'Bus 58 Agdal', 'Local bus through Agdal and Hay Riad.', NULL, 34.014600, -6.848200, 'BUS', '58', 'Agdal', 'Prince Moulay Abdellah', 20.00, 22, now(), now()),
('00000000-0000-4000-8000-520003000000', '00000000-0000-4000-8000-102000100000', 'Petit taxi Rabat', 'Small blue taxis, short hops.', NULL, 34.023900, -6.836800, 'TAXI', NULL, 'Anywhere in city', 'Stadium area', 70.00, 15, now(), now()),
('00000000-0000-4000-8000-530001000000', '00000000-0000-4000-8000-103000100000', 'Bus L8 Stadium', 'Night-frequency bus on match days.', NULL, 31.632200, -7.983500, 'BUS', 'L8', 'Jemaa el-Fnaa', 'Grand Stade', 20.00, 28, now(), now()),
('00000000-0000-4000-8000-530002000000', '00000000-0000-4000-8000-103000100000', 'Petit taxi Marrakech', 'Beige taxis, agree the fare first.', NULL, 31.626800, -7.992000, 'TAXI', NULL, 'Medina gates', 'Grand Stade', 60.00, 18, now(), now()),
('00000000-0000-4000-8000-530003000000', '00000000-0000-4000-8000-103000100000', 'Medina walking route', 'Walk to the shuttle hub, then ride.', NULL, 31.630100, -7.986200, 'WALK', NULL, 'Jemaa el-Fnaa', 'Stadium shuttle hub', 0.00, 45, now(), now()),
('00000000-0000-4000-8000-540001000000', '00000000-0000-4000-8000-104000100000', 'Bus 15 Ville Nouvelle', 'Connects the new town to the stadium road.', NULL, 34.030900, -4.994000, 'BUS', '15', 'Ville Nouvelle', 'Stade de Fes', 20.00, 30, now(), now()),
('00000000-0000-4000-8000-540002000000', '00000000-0000-4000-8000-104000100000', 'Petit taxi Fes', 'Red taxis, cheap short rides.', NULL, 34.036800, -5.000900, 'TAXI', NULL, 'Bab Boujloud', 'Stade de Fes', 55.00, 20, now(), now()),
('00000000-0000-4000-8000-540003000000', '00000000-0000-4000-8000-104000100000', 'Medina walking route', 'Through the blue gate to the shuttle hub.', NULL, 34.035200, -5.004200, 'WALK', NULL, 'Bab Boujloud', 'Stadium shuttle hub', 0.00, 40, now(), now()),
('00000000-0000-4000-8000-550001000000', '00000000-0000-4000-8000-105000100000', 'Al Boraq shuttle link', 'High-speed station to stadium shuttle.', NULL, 35.760800, -5.834200, 'TRAIN', 'Al Boraq', 'Tanger Ville', 'Grand Stade area', 80.00, 35, now(), now()),
('00000000-0000-4000-8000-550002000000', '00000000-0000-4000-8000-105000100000', 'Bus 24 Corniche', 'Coastal route past the fan zone.', NULL, 35.764900, -5.827500, 'BUS', '24', 'Malabata', 'Ibn Battuta Stadium', 20.00, 26, now(), now()),
('00000000-0000-4000-8000-550003000000', '00000000-0000-4000-8000-105000100000', 'Petit taxi Tanger', 'Blue taxis around the bay.', NULL, 35.758300, -5.831100, 'TAXI', NULL, 'Kasbah', 'Stadium area', 65.00, 18, now(), now()),
('00000000-0000-4000-8000-560001000000', '00000000-0000-4000-8000-106000100000', 'Bus 12 Bay Line', 'Runs the full bay to the stadium turnstiles.', NULL, 30.422700, -9.596900, 'BUS', '12', 'Marina', 'Grand Stade d''Agadir', 20.00, 24, now(), now()),
('00000000-0000-4000-8000-560002000000', '00000000-0000-4000-8000-106000100000', 'Grand taxi Agadir', 'Shared big taxis, fixed routes.', NULL, 30.418500, -9.593800, 'TAXI', NULL, 'Talborjt', 'Grand Stade area', 80.00, 25, now(), now()),
('00000000-0000-4000-8000-560003000000', '00000000-0000-4000-8000-106000100000', 'Beachfront promenade walk', 'Flat stroll from the marina to the fan zone.', NULL, 30.424800, -9.599100, 'WALK', NULL, 'Marina', 'Bay Fan Zone', 0.00, 50, now(), now())
ON CONFLICT (id) DO NOTHING;

-- ----------------------------------------------------------------- places --
-- 4 per city (24); all 4 types used, FAN_ZONE in every city.
INSERT INTO places (id, city_id, name, description, image_url, latitude, longitude, type, created_at, updated_at) VALUES
-- Casablanca (01)
('00000000-0000-4000-8000-610001000000', '00000000-0000-4000-8000-101000100000', 'Hassan II Mosque', 'Ocean-top mosque with the tallest minaret in the world.', NULL, 33.608300, -7.632500, 'ATTRACTION', now(), now()),
('00000000-0000-4000-8000-610002000000', '00000000-0000-4000-8000-101000100000', 'Anfa Fan Zone', 'Official screens, food trucks, live music.', NULL, 33.577800, -7.592100, 'FAN_ZONE', now(), now()),
('00000000-0000-4000-8000-610003000000', '00000000-0000-4000-8000-101000100000', 'Corniche Opening Ceremony', 'Beachfront show kicking off the tournament.', NULL, 33.595000, -7.619700, 'EVENT', now(), now()),
('00000000-0000-4000-8000-610004000000', '00000000-0000-4000-8000-101000100000', 'Casa Voyageurs Station', 'Main rail hub with airport link.', NULL, 33.579200, -7.598900, 'STATION', now(), now()),
-- Rabat (02)
('00000000-0000-4000-8000-620001000000', '00000000-0000-4000-8000-102000100000', 'Hassan Tower', 'Unfinished 12th-century minaret landmark.', NULL, 34.020700, -6.840800, 'ATTRACTION', now(), now()),
('00000000-0000-4000-8000-620002000000', '00000000-0000-4000-8000-102000100000', 'Mechouar Fan Zone', 'Capital fan zone beside the stadium esplanade.', NULL, 34.024100, -6.836900, 'FAN_ZONE', now(), now()),
('00000000-0000-4000-8000-620003000000', '00000000-0000-4000-8000-102000100000', 'Kasbah Sound & Light Show', 'Nightly illuminated history on the Udayas walls.', NULL, 34.031100, -6.842000, 'EVENT', now(), now()),
('00000000-0000-4000-8000-620004000000', '00000000-0000-4000-8000-102000100000', 'Rabat Agdal Station', 'Commuter and intercity rail stop.', NULL, 34.009800, -6.844700, 'STATION', now(), now()),
-- Marrakech (03)
('00000000-0000-4000-8000-630001000000', '00000000-0000-4000-8000-103000100000', 'Jemaa el-Fnaa', 'The famous square — storytellers, drums, food.', NULL, 31.625800, -7.989100, 'ATTRACTION', now(), now()),
('00000000-0000-4000-8000-630002000000', '00000000-0000-4000-8000-103000100000', 'Jardin Majorelle', 'Cobalt-blue gardens and Berber museum.', NULL, 31.641700, -8.003100, 'ATTRACTION', now(), now()),
('00000000-0000-4000-8000-630003000000', '00000000-0000-4000-8000-103000100000', 'Marrakech Fan Park', 'Palm-shaded fan park with big screens.', NULL, 31.634100, -7.982500, 'FAN_ZONE', now(), now()),
('00000000-0000-4000-8000-630004000000', '00000000-0000-4000-8000-103000100000', 'Marrakech Railway Station', 'Rail link to Casablanca and the coast.', NULL, 31.630300, -8.010100, 'STATION', now(), now()),
-- Fes (04)
('00000000-0000-4000-8000-640001000000', '00000000-0000-4000-8000-104000100000', 'Chouara Tannery', 'Centuries-old leather dyeing pits.', NULL, 34.038500, -4.985400, 'ATTRACTION', now(), now()),
('00000000-0000-4000-8000-640002000000', '00000000-0000-4000-8000-104000100000', 'Bou Inania Madrasa', 'Marinid masterpiece on the medina main street.', NULL, 34.037900, -5.000600, 'ATTRACTION', now(), now()),
('00000000-0000-4000-8000-640003000000', '00000000-0000-4000-8000-104000100000', 'Bab Boujloud Fan Zone', 'Blue-gate fan zone with medina views.', NULL, 34.036200, -5.002700, 'FAN_ZONE', now(), now()),
('00000000-0000-4000-8000-640004000000', '00000000-0000-4000-8000-104000100000', 'Fes Railway Station', 'Rail gateway on the new-town side.', NULL, 34.023300, -4.985900, 'STATION', now(), now()),
-- Tangier (05)
('00000000-0000-4000-8000-650001000000', '00000000-0000-4000-8000-105000100000', 'Kasbah Museum', 'Old palace telling Tangier''s stories.', NULL, 35.724600, -5.817100, 'ATTRACTION', now(), now()),
('00000000-0000-4000-8000-650002000000', '00000000-0000-4000-8000-105000100000', 'Malabata Fan Zone', 'Sea-breeze fan zone at the marina.', NULL, 35.758200, -5.804900, 'FAN_ZONE', now(), now()),
('00000000-0000-4000-8000-650003000000', '00000000-0000-4000-8000-105000100000', 'Strait Jazz Nights', 'Open-air concerts between matches.', NULL, 35.779400, -5.811300, 'EVENT', now(), now()),
('00000000-0000-4000-8000-650004000000', '00000000-0000-4000-8000-105000100000', 'Tanger Ville Station', 'Al Boraq high-speed rail terminal.', NULL, 35.760100, -5.833700, 'STATION', now(), now()),
-- Agadir (06)
('00000000-0000-4000-8000-660001000000', '00000000-0000-4000-8000-106000100000', 'Agadir Oufella Kasbah', 'Hilltop ruins with a full-bay panorama.', NULL, 30.419700, -9.599800, 'ATTRACTION', now(), now()),
('00000000-0000-4000-8000-660002000000', '00000000-0000-4000-8000-106000100000', 'Bay Fan Zone', 'Beach fan zone steps from the promenade.', NULL, 30.424200, -9.596900, 'FAN_ZONE', now(), now()),
('00000000-0000-4000-8000-660003000000', '00000000-0000-4000-8000-106000100000', 'Beach Volley Showdown', 'Free-to-watch tournament on the sand.', NULL, 30.415800, -9.593500, 'EVENT', now(), now()),
('00000000-0000-4000-8000-660004000000', '00000000-0000-4000-8000-106000100000', 'Agadir Bus Hub', 'Regional and stadium-shuttle terminus.', NULL, 30.412900, -9.594200, 'STATION', now(), now())
ON CONFLICT (id) DO NOTHING;
