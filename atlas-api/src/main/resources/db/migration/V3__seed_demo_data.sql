-- V3: seed reference + demo data
-- Owner: M3 (backend catalog), co-reviewed by M1. See docs/database.md.
--
-- Idempotent by design: deterministic UUIDs + ON CONFLICT DO NOTHING, so re-running
-- the migration (or applying it to a database that already has this data) is safe.
-- Never edit this file after it is merged — add a new V<n>__seed_<topic>.sql instead.

-- Reference data: roles must exist before a user can register (FK from user_roles).
INSERT INTO roles (id, name) VALUES
    ('00000000-0000-0000-0000-000000000001', 'USER'),
    ('00000000-0000-0000-0000-000000000002', 'ADMIN')
ON CONFLICT DO NOTHING;

-- Six host cities for the World Cup 2030.
INSERT INTO cities (id, name, slug, stadium_name, stadium_capacity, latitude, longitude, description) VALUES
    ('11111111-1111-1111-1111-111111111101', 'Casablanca', 'casablanca', 'Stade Mohammed V',           67000, 33.5731, -7.5898, 'Morocco''s economic capital and a major World Cup host city, home to the Stade Mohammed V and a lively Atlantic seafront.'),
    ('11111111-1111-1111-1111-111111111102', 'Rabat',      'rabat',      'Prince Moulay Abdellah Stadium', 68000, 34.0209, -6.8416, 'The capital city, blending historic medina streets with modern government districts and the Bouregreg riverfront.'),
    ('11111111-1111-1111-1111-111111111103', 'Marrakech',  'marrakech',  'Marrakech Stadium',           45000, 31.6295, -7.9811, 'The red city, famous for its medina, souks and Jemaa el-Fnaa square, with the Atlas Mountains on the horizon.'),
    ('11111111-1111-1111-1111-111111111104', 'Tanger',     'tanger',     'Ibn Batouta Stadium',         65000, 35.7595, -5.8340, 'A northern port city where the Mediterranean meets the Atlantic, with a distinctive international heritage.'),
    ('11111111-1111-1111-1111-111111111105', 'Agadir',     'agadir',     'Adrar Stadium',               45000, 30.4278, -9.5981, 'A sunny seaside resort city in the south, known for its long sandy beach and relaxed atmosphere.'),
    ('11111111-1111-1111-1111-111111111106', 'Fès',        'fes',        'Fez Stadium',                 45000, 34.0331, -5.0003, 'Morocco''s spiritual and cultural heart, whose ancient medina Fes el Bali is a UNESCO World Heritage site.')
ON CONFLICT DO NOTHING;

-- Matches: a few fixtures per host city.
INSERT INTO matches (id, city_id, match_code, home_team, away_team, kickoff_at, stage) VALUES
    ('22222222-2222-2222-2222-222222220101', '11111111-1111-1111-1111-111111111101', 'WC30-CAS-01', 'Morocco',   'Brazil',      '2030-06-13T21:00:00Z', 'GROUP_STAGE'),
    ('22222222-2222-2222-2222-222222220102', '11111111-1111-1111-1111-111111111101', 'WC30-CAS-02', 'Spain',     'Japan',       '2030-06-18T18:00:00Z', 'GROUP_STAGE'),
    ('22222222-2222-2222-2222-222222220201', '11111111-1111-1111-1111-111111111102', 'WC30-RAB-01', 'Argentina', 'Germany',     '2030-06-14T18:00:00Z', 'GROUP_STAGE'),
    ('22222222-2222-2222-2222-222222220202', '11111111-1111-1111-1111-111111111102', 'WC30-RAB-02', 'Portugal',  'Uruguay',     '2030-06-20T21:00:00Z', 'GROUP_STAGE'),
    ('22222222-2222-2222-2222-222222220301', '11111111-1111-1111-1111-111111111103', 'WC30-MAR-01', 'France',    'Netherlands', '2030-06-15T21:00:00Z', 'GROUP_STAGE'),
    ('22222222-2222-2222-2222-222222220302', '11111111-1111-1111-1111-111111111103', 'WC30-MAR-02', 'Italy',     'Mexico',      '2030-06-21T18:00:00Z', 'GROUP_STAGE'),
    ('22222222-2222-2222-2222-222222220401', '11111111-1111-1111-1111-111111111104', 'WC30-TAN-01', 'England',   'Croatia',     '2030-06-16T21:00:00Z', 'GROUP_STAGE'),
    ('22222222-2222-2222-2222-222222220402', '11111111-1111-1111-1111-111111111104', 'WC30-TAN-02', 'Colombia',  'Senegal',     '2030-06-22T18:00:00Z', 'GROUP_STAGE'),
    ('22222222-2222-2222-2222-222222220501', '11111111-1111-1111-1111-111111111105', 'WC30-AGA-01', 'Belgium',   'Egypt',       '2030-06-17T18:00:00Z', 'GROUP_STAGE'),
    ('22222222-2222-2222-2222-222222220502', '11111111-1111-1111-1111-111111111105', 'WC30-AGA-02', 'Nigeria',   'Canada',      '2030-06-23T21:00:00Z', 'GROUP_STAGE'),
    ('22222222-2222-2222-2222-222222220601', '11111111-1111-1111-1111-111111111106', 'WC30-FES-01', 'Switzerland','USA',         '2030-06-19T18:00:00Z', 'GROUP_STAGE'),
    ('22222222-2222-2222-2222-222222220602', '11111111-1111-1111-1111-111111111106', 'WC30-FES-02', 'Croatia',   'Ghana',       '2030-06-24T21:00:00Z', 'GROUP_STAGE')
ON CONFLICT DO NOTHING;

-- Hotels.
INSERT INTO hotels (id, city_id, name, type, stars, price_per_night, rating_avg, distance_km, latitude, longitude) VALUES
    ('33333333-3333-3333-3333-333333330101', '11111111-1111-1111-1111-111111111101', 'Four Seasons Hotel Casablanca', 'HOTEL', 5, 4200.00, 4.70, 3.2, 33.5940, -7.6700),
    ('33333333-3333-3333-3333-333333330102', '11111111-1111-1111-1111-111111111101', 'Royal Mansour Casablanca',     'HOTEL', 5, 5100.00, 4.80, 2.5, 33.5949, -7.6196),
    ('33333333-3333-3333-3333-333333330201', '11111111-1111-1111-1111-111111111102', 'Sofitel Jardin des Roses',     'HOTEL', 5, 2600.00, 4.50, 1.8, 34.0132, -6.8330),
    ('33333333-3333-3333-3333-333333330301', '11111111-1111-1111-1111-111111111103', 'La Mamounia',                  'HOTEL', 5, 4800.00, 4.90, 5.4, 31.6213, -7.9908),
    ('33333333-3333-3333-3333-333333330302', '11111111-1111-1111-1111-111111111103', 'Riad Yasmine',                 'RIAD',  4, 1200.00, 4.60, 4.1, 31.6290, -7.9880),
    ('33333333-3333-3333-3333-333333330401', '11111111-1111-1111-1111-111111111104', 'Hilton Tanger Al Houara',      'HOTEL', 5, 2200.00, 4.40, 12.0, 35.7860, -5.9210),
    ('33333333-3333-3333-3333-333333330501', '11111111-1111-1111-1111-111111111105', 'Sofitel Agadir Thalassa',      'HOTEL', 5, 2400.00, 4.50, 6.3, 30.4200, -9.6100),
    ('33333333-3333-3333-3333-333333330601', '11111111-1111-1111-1111-111111111106', 'Palais Amani',                 'RIAD',  5, 1800.00, 4.70, 3.7, 34.0620, -4.9770)
ON CONFLICT DO NOTHING;

-- Restaurants.
INSERT INTO restaurants (id, city_id, name, cuisine, price_level, rating_avg, distance_km, latitude, longitude) VALUES
    ('44444444-4444-4444-4444-444444440101', '11111111-1111-1111-1111-111111111101', 'La Sqala',        'Moroccan', 'MID',     4.40, 2.9, 33.6020, -7.6130),
    ('44444444-4444-4444-4444-444444440102', '11111111-1111-1111-1111-111111111101', 'Le Cabestan',     'Seafood',  'PREMIUM', 4.50, 4.1, 33.5980, -7.6710),
    ('44444444-4444-4444-4444-444444440201', '11111111-1111-1111-1111-111111111102', 'Dar Naji',        'Moroccan', 'MID',     4.30, 2.2, 34.0250, -6.8360),
    ('44444444-4444-4444-4444-444444440301', '11111111-1111-1111-1111-111111111103', 'Nomad',           'Moroccan', 'MID',     4.60, 4.5, 31.6280, -7.9880),
    ('44444444-4444-4444-4444-444444440401', '11111111-1111-1111-1111-111111111104', 'Café Hafa',       'Moroccan', 'BUDGET',  4.20, 3.8, 35.7890, -5.8120),
    ('44444444-4444-4444-4444-444444440501', '11111111-1111-1111-1111-111111111105', 'Le Jardin d''Eau','Moroccan', 'MID',     4.30, 5.9, 30.4250, -9.6010),
    ('44444444-4444-4444-4444-444444440601', '11111111-1111-1111-1111-111111111106', 'Dar Roumana',     'Moroccan', 'PREMIUM', 4.70, 3.5, 34.0630, -4.9760)
ON CONFLICT DO NOTHING;

-- Transport options (Hotel / city centre -> Stadium).
INSERT INTO transport (id, city_id, mode, line_name, from_area, to_area, price, duration_min) VALUES
    ('55555555-5555-5555-5555-555555550101', '11111111-1111-1111-1111-111111111101', 'TRAM',  'T1',      'Casablanca Centre', 'Stade Mohammed V',   6.00, 25),
    ('55555555-5555-5555-5555-555555550102', '11111111-1111-1111-1111-111111111101', 'TAXI',  'Petit Taxi', 'Ain Diab',       'Stade Mohammed V',  35.00, 20),
    ('55555555-5555-5555-5555-555555550201', '11111111-1111-1111-1111-111111111102', 'TRAM',  'T2',      'Rabat Agdal',       'Prince Moulay Abdellah Stadium', 6.00, 22),
    ('55555555-5555-5555-5555-555555550301', '11111111-1111-1111-1111-111111111103', 'BUS',   'L11',     'Jemaa el-Fnaa',     'Marrakech Stadium', 5.00, 30),
    ('55555555-5555-5555-5555-555555550401', '11111111-1111-1111-1111-111111111104', 'TRAIN', 'Tanger-Ville', 'Tanger Ville',  'Ibn Batouta Stadium', 10.00, 18),
    ('55555555-5555-5555-5555-555555550501', '11111111-1111-1111-1111-111111111105', 'BUS',   'A1',      'Agadir Centre',     'Adrar Stadium',     5.00, 28),
    ('55555555-5555-5555-5555-555555550601', '11111111-1111-1111-1111-111111111106', 'TAXI',  'Petit Taxi', 'Fes el Bali',   'Fez Stadium',      30.00, 20)
ON CONFLICT DO NOTHING;

-- Places: attractions, fan zones, events, stations.
INSERT INTO places (id, city_id, type, name, description, latitude, longitude) VALUES
    ('66666666-6666-6666-6666-666666660101', '11111111-1111-1111-1111-111111111101', 'ATTRACTION', 'Hassan II Mosque',        'One of Morocco''s most famous landmarks, standing on the Casablanca shoreline.', 33.6084, -7.6326),
    ('66666666-6666-6666-6666-666666660102', '11111111-1111-1111-1111-111111111101', 'FAN_ZONE',    'Casablanca Fan Zone',     'Official fan zone with screens, food stalls and live entertainment.',           33.5920, -7.6200),
    ('66666666-6666-6666-6666-666666660201', '11111111-1111-1111-1111-111111111102', 'ATTRACTION', 'Kasbah of the Udayas',   'Historic kasbah overlooking the Bouregreg river and the Atlantic.',             34.0310, -6.8360),
    ('66666666-6666-6666-6666-666666660202', '11111111-1111-1111-1111-111111111102', 'STATION',    'Rabat Ville Station',    'Main railway station connecting Rabat to the rest of Morocco.',                 34.0160, -6.8350),
    ('66666666-6666-6666-6666-666666660301', '11111111-1111-1111-1111-111111111103', 'ATTRACTION', 'Jemaa el-Fnaa',          'Famous central square and cultural landmark of Marrakech.',                     31.6258, -7.9891),
    ('66666666-6666-6666-6666-666666660302', '11111111-1111-1111-1111-111111111103', 'FAN_ZONE',    'Marrakech Fan Zone',     'Fan gathering point near the medina with big screens and local food.',          31.6270, -7.9900),
    ('66666666-6666-6666-6666-666666660401', '11111111-1111-1111-1111-111111111104', 'ATTRACTION', 'Kasbah Museum of Tangier','Historic museum located in the old kasbah of Tangier.',                         35.7870, -5.8130),
    ('66666666-6666-6666-6666-666666660501', '11111111-1111-1111-1111-111111111105', 'ATTRACTION', 'Agadir Beach',           'Long Atlantic beach popular with visitors and locals.',                         30.4210, -9.6200),
    ('66666666-6666-6666-6666-666666660502', '11111111-1111-1111-1111-111111111105', 'EVENT',      'Agadir Sunset Festival', 'Beachfront music and culture event during the tournament.',                     30.4240, -9.6150),
    ('66666666-6666-6666-6666-666666660601', '11111111-1111-1111-1111-111111111106', 'ATTRACTION', 'Fes el Bali',            'Historic walled medina and UNESCO World Heritage site.',                        34.0650, -4.9750)
ON CONFLICT DO NOTHING;
