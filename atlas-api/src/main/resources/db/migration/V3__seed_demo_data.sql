-- =============================================================================
-- V3 — Demo data.
--
-- Development/demo reference data only: six host cities, their venues, the
-- illustrative fixture list, the discovery catalog, community channels and the
-- onboarding quiz. This reproduces exactly the data the application previously
-- seeded at startup, including the derived distances-to-venue / distance-to-
-- transit values, which are computed here rather than at runtime.
--
-- Fixtures are illustrative sample data for a demo, not a real schedule.
--
-- To run without demo data, remove this migration before first start (or
-- delete its row from flyway_schema_history and the seeded rows).
-- =============================================================================

-- Deterministic: every row here is inserted in one transaction by Flyway.

-- -----------------------------------------------------------------------------
-- Host cities
-- -----------------------------------------------------------------------------
INSERT INTO cities (id, slug, name, country, description, latitude, longitude, image, creation_time)
VALUES (gen_random_uuid()::text, 'casablanca', 'Casablanca', 'Morocco', 'Morocco''s largest city and economic capital on the Atlantic coast — Art Deco boulevards, the iconic Hassan II Mosque, and a legendary football culture.', 33.5731, -7.5898, 'https://images.unsplash.com/photo-1539020140153-e479b8c22e70?auto=format&fit=crop&w=1600&q=80', 0);
INSERT INTO cities (id, slug, name, country, description, latitude, longitude, image, creation_time)
VALUES (gen_random_uuid()::text, 'rabat', 'Rabat', 'Morocco', 'The capital — a calm coastal blend of royal history, the Kasbah of the Udayas, and modern boulevards along the Bou Regreg river.', 34.0209, -6.8416, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/a/ae/Kasbah_of_the_Oudayas%2C_Rabat%2C_Morocco.jpg/1920px-Kasbah_of_the_Oudayas%2C_Rabat%2C_Morocco.jpg', 0);
INSERT INTO cities (id, slug, name, country, description, latitude, longitude, image, creation_time)
VALUES (gen_random_uuid()::text, 'marrakech', 'Marrakech', 'Morocco', 'The Red City — a labyrinth of souks, the Koutoubia minaret, and the electric Jemaa el-Fnaa square under the Atlas skyline.', 31.6295, -7.9811, 'https://images.unsplash.com/photo-1597211833712-5e41faa202ea?auto=format&fit=crop&w=1600&q=80', 0);
INSERT INTO cities (id, slug, name, country, description, latitude, longitude, image, creation_time)
VALUES (gen_random_uuid()::text, 'tangier', 'Tangier', 'Morocco', 'The White City where the Mediterranean meets the Atlantic — a historic port of writers and travelers, minutes from Europe by ferry.', 35.7595, -5.834, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/e/ed/Panorama_Tanger_Bay_Tangier_Marokko.jpg/1920px-Panorama_Tanger_Bay_Tangier_Marokko.jpg', 0);
INSERT INTO cities (id, slug, name, country, description, latitude, longitude, image, creation_time)
VALUES (gen_random_uuid()::text, 'agadir', 'Agadir', 'Morocco', 'Morocco''s resort capital — ten kilometers of golden beach, a palm-lined marina, and 300 days of sun a year.', 30.4278, -9.5981, 'https://images.unsplash.com/photo-1489749798305-4fea3ae63d43?auto=format&fit=crop&w=1600&q=80', 0);
INSERT INTO cities (id, slug, name, country, description, latitude, longitude, image, creation_time)
VALUES (gen_random_uuid()::text, 'fez', 'Fez', 'Morocco', 'The spiritual and cultural heart of Morocco — the world''s largest car-free urban area, in the maze of Fes el-Bali.', 34.0331, -5.0003, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/1/1b/Bab_Bou_Jeloud-Fez.jpg/1920px-Bab_Bou_Jeloud-Fez.jpg', 0);

-- -----------------------------------------------------------------------------
-- Venues (one per host city in this dataset)
-- -----------------------------------------------------------------------------
INSERT INTO stadiums (id, city_id, name, address, latitude, longitude, capacity, image, note, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'casablanca'), 'Grand Stade de Casablanca', 'Bouskoura, Grand Casablanca', 33.3889, -7.6114, 93000, 'https://images.unsplash.com/photo-1489944440615-453fc2b6a9a9?auto=format&fit=crop&w=1600&q=80', 'Planned centerpiece venue of the Moroccan bid.', 0);
INSERT INTO stadiums (id, city_id, name, address, latitude, longitude, capacity, image, note, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'rabat'), 'Prince Moulay Abdellah Stadium', 'Hay Riad, Rabat', 33.9563, -6.8798, 68000, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/0/09/Moulay_Abdellah_Stadium.jpg/1920px-Moulay_Abdellah_Stadium.jpg', 'Rebuilt modern arena in the capital.', 0);
INSERT INTO stadiums (id, city_id, name, address, latitude, longitude, capacity, image, note, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'marrakech'), 'Grand Stade de Marrakech', 'Route de Ouarzazate, Marrakech', 31.4219, -8.0269, 45000, 'https://images.unsplash.com/photo-1574629810360-7efbbe195018?auto=format&fit=crop&w=1600&q=80', 'Atlas foothills arena east of the city.', 0);
INSERT INTO stadiums (id, city_id, name, address, latitude, longitude, capacity, image, note, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'tangier'), 'Ibn Batouta Stadium', 'Zone de Tanger Ville, Tangier', 35.7275, -5.9197, 65000, 'https://images.unsplash.com/photo-1522778119026-d647f0596c20?auto=format&fit=crop&w=1600&q=80', 'Named after the city''s famous traveler.', 0);
INSERT INTO stadiums (id, city_id, name, address, latitude, longitude, capacity, image, note, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'agadir'), 'Grand Stade d''Agadir', 'Route d''Essaouira, Agadir', 30.3767, -9.5417, 45000, 'https://images.unsplash.com/photo-1431324155629-1a6deb1dec8d?auto=format&fit=crop&w=1600&q=80', 'Home of Hassania Agadir, minutes from the beach.', 0);
INSERT INTO stadiums (id, city_id, name, address, latitude, longitude, capacity, image, note, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'fez'), 'Complexe Sportif de Fès', 'Route d''Immouzer, Fez', 33.9705, -4.9528, 45000, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/1/1c/Complexe_sportif_de_F%C3%A8s.jpg/1920px-Complexe_sportif_de_F%C3%A8s.jpg', 'Historic venue of MAS Fez.', 0);

-- -----------------------------------------------------------------------------
-- Fixtures: kickoff is JUNE_8_2030 + day offset + hour (UTC) -> epoch millis
-- -----------------------------------------------------------------------------
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'Morocco', 'Argentina', 1907917200000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'casablanca'),
        (SELECT id FROM cities WHERE slug = 'casablanca'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'Brazil', 'Japan', 1908100800000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'casablanca'),
        (SELECT id FROM cities WHERE slug = 'casablanca'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'France', 'Netherlands', 1908435600000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'casablanca'),
        (SELECT id FROM cities WHERE slug = 'casablanca'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'Spain', 'Portugal', 1908007200000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'rabat'),
        (SELECT id FROM cities WHERE slug = 'rabat'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'Germany', 'Croatia', 1908273600000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'rabat'),
        (SELECT id FROM cities WHERE slug = 'rabat'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'Morocco', 'Nigeria', 1908608400000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'rabat'),
        (SELECT id FROM cities WHERE slug = 'rabat'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'England', 'Senegal', 1907996400000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'marrakech'),
        (SELECT id FROM cities WHERE slug = 'marrakech'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'Belgium', 'Egypt', 1908180000000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'marrakech'),
        (SELECT id FROM cities WHERE slug = 'marrakech'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'Italy', 'Mexico', 1908086400000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'tangier'),
        (SELECT id FROM cities WHERE slug = 'tangier'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'USA', 'Colombia', 1908356400000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'tangier'),
        (SELECT id FROM cities WHERE slug = 'tangier'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'Uruguay', 'South Korea', 1908172800000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'agadir'),
        (SELECT id FROM cities WHERE slug = 'agadir'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'Denmark', 'Ghana', 1908442800000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'agadir'),
        (SELECT id FROM cities WHERE slug = 'agadir'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'Switzerland', 'Australia', 1908255600000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'fez'),
        (SELECT id FROM cities WHERE slug = 'fez'), 'SCHEDULED', 0);
INSERT INTO matches (id, team_a, team_b, date_time, stadium_id, city_id, status, creation_time)
VALUES (gen_random_uuid()::text, 'Saudi Arabia', 'Canada', 1908525600000,
        (SELECT s.id FROM stadiums s JOIN cities c ON c.id = s.city_id WHERE c.slug = 'fez'),
        (SELECT id FROM cities WHERE slug = 'fez'), 'SCHEDULED', 0);

-- -----------------------------------------------------------------------------
-- Discovery catalog (hotels, restaurants, attractions, fan zones, stations).
-- distance_to_stadium_km is measured to the city's venue;
-- distance_to_transit_km is measured to the nearest other station in the city.
-- -----------------------------------------------------------------------------
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'casablanca'), 'hotel', 'Hotel Central Casablanca', 'Art Deco landmark a short tram ride from the stadium, with a rooftop breakfast overlooking the port.', 'https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=1600&q=80', 'Boulevard Mohammed V', 33.5899, -7.6039,
        4, 950, NULL, NULL, NULL, 4.5, 128,
        22.4, 1.9, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'casablanca'), 'hotel', 'Atlantic Palace Suites', 'Spacious suites near the corniche, popular with families during tournament weeks.', 'https://images.unsplash.com/photo-1551882547-ff40c63fe5fa?auto=format&fit=crop&w=1600&q=80', 'Avenue de la Corniche', 33.5955, -7.6325,
        5, 1650, NULL, NULL, NULL, 4.7, 96,
        23.1, 1.5, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'casablanca'), 'hotel', 'Bouskoura Stadium Lodge', 'Simple, quiet rooms closest to the Grand Stade — the practical match-day pick.', 'https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=1600&q=80', 'Bouskoura', 33.3935, -7.6188,
        3, 480, NULL, NULL, NULL, 4.1, 54,
        0.9, 23.2, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'casablanca'), 'restaurant', 'Dar Dada', 'Home-style Moroccan tagines and couscous in a restored medina house.', 'https://images.unsplash.com/photo-1512058564366-18510be2db19?auto=format&fit=crop&w=1600&q=80', 'Old Medina', 33.5985, -7.612,
        NULL, NULL, 'Moroccan', 140, NULL, 4.6, 210,
        23.3, 0.7, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'casablanca'), 'restaurant', 'Le Corniche Grill', 'Seafood grills on the Atlantic promenade — book ahead on match days.', 'https://images.unsplash.com/photo-1555396273-367ea4eb4db5?auto=format&fit=crop&w=1600&q=80', 'Corniche Ain Diab', 33.5928, -7.637,
        NULL, NULL, 'Seafood', 220, NULL, 4.4, 167,
        22.8, 2.0, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'casablanca'), 'restaurant', 'Stadium Street Burgers', 'Fast, filling and open late — the classic pre-match quick stop.', 'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=1600&q=80', 'Route de Bouskoura', 33.4002, -7.6073,
        NULL, NULL, 'Fast Food', 60, NULL, 4, 88,
        1.3, 22.4, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'casablanca'), 'attraction', 'Hassan II Mosque', 'The iconic oceanfront mosque with the tallest minaret in the world — guided visits daily.', 'https://images.unsplash.com/photo-1548013146-72479768bada?auto=format&fit=crop&w=1600&q=80', 'Boulevard Sidi Mohammed Ben Abdellah', 33.6083, -7.6325,
        NULL, NULL, NULL, NULL, NULL, 4.8, 512,
        24.5, 1.5, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'casablanca'), 'attraction', 'Old Medina Walk', 'A compact historic quarter of markets and Portuguese-era walls, best in the morning.', 'https://images.unsplash.com/photo-1489749798305-4fea3ae63d43?auto=format&fit=crop&w=1600&q=80', 'Old Medina', 33.596, -7.6173,
        NULL, NULL, NULL, NULL, NULL, 4.2, 187,
        23.0, 0.7, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'casablanca'), 'fan_zone', 'Casablanca Official Fan Zone', 'Giant screens, food stalls and live music on match days — the city''s biggest fan gathering.', 'https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=1600&q=80', 'Place Mohammed V', 33.5896, -7.603,
        NULL, NULL, NULL, NULL, 1907164800000, 4.5, 64,
        22.3, 2.0, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'casablanca'), 'station', 'Casa-Port Station', 'Main rail hub connecting Casablanca with Rabat, Tangier and the airport.', 'https://images.unsplash.com/photo-1474487548417-781cb71495f3?auto=format&fit=crop&w=1600&q=80', 'Boulevard Houphouët-Boigny', 33.6018, -7.6187,
        NULL, NULL, NULL, NULL, NULL, 4.3, 74,
        23.7, NULL, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'rabat'), 'hotel', 'Riad Kasbah Rabat', 'Boutique riad inside the Udayas kasbah — quiet courtyards and mint tea on arrival.', 'https://images.unsplash.com/photo-1539020140153-e479b8c22e70?auto=format&fit=crop&w=1600&q=80', 'Kasbah des Oudaias', 34.0209, -6.8416,
        4, 820, NULL, NULL, NULL, 4.6, 142,
        8.0, 5.5, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'rabat'), 'hotel', 'Hay Riad Business Hotel', 'Modern rooms halfway between the stadium and the government quarter.', 'https://images.unsplash.com/photo-1590073242678-70ee3fc28e8e?auto=format&fit=crop&w=1600&q=80', 'Hay Riad', 33.9563, -6.8798,
        4, 740, NULL, NULL, NULL, 4.3, 89,
        0.0, 3.2, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'rabat'), 'restaurant', 'Table du Bou Regreg', 'Riverside dining with views over the kasbah — Moroccan classics done carefully.', 'https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1600&q=80', 'Bab El Had', 34.0132, -6.8362,
        NULL, NULL, 'Moroccan', 160, NULL, 4.5, 198,
        7.5, 4.8, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'rabat'), 'restaurant', 'Agdal Vegetarian Kitchen', 'Seasonal vegetarian plates, fresh juices and great breakfasts.', 'https://images.unsplash.com/photo-1512621776951-a57141f2eefd?auto=format&fit=crop&w=1600&q=80', 'Agdal', 33.9716, -6.8498,
        NULL, NULL, 'Vegetarian', 90, NULL, 4.4, 76,
        3.2, 0.0, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'rabat'), 'attraction', 'Kasbah of the Udayas', 'Blue-and-white lanes above the ocean at the mouth of the Bou Regreg.', 'https://thumb.wikimedia.org/wikipedia/commons/thumb/a/ab/Rabat_Kasbah_Oudayas_%282%29.jpg/1280px-Rabat_Kasbah_Oudayas_%282%29.jpg', 'Rabat Medina', 34.0209, -6.8416,
        NULL, NULL, NULL, NULL, NULL, 4.7, 341,
        8.0, 5.5, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'rabat'), 'fan_zone', 'Rabat Fan Festival', 'Family-friendly fan zone between the stadium and the river, with concerts on weekends.', 'https://images.unsplash.com/photo-1533174072545-7a4b6ad7a6c3?auto=format&fit=crop&w=1600&q=80', 'Bouregreg riverfront', 34.0205, -6.838,
        NULL, NULL, NULL, NULL, 1907251200000, 4.4, 58,
        8.1, 5.5, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'rabat'), 'station', 'Rabat Agdal Station', 'Fast Al Boraq connections to Casablanca, Tangier and Marrakech.', 'https://images.unsplash.com/photo-1474487548417-781cb71495f3?auto=format&fit=crop&w=1600&q=80', 'Av. Mohammed VI', 33.9716, -6.8498,
        NULL, NULL, NULL, NULL, NULL, 4.4, 61,
        3.2, NULL, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'marrakech'), 'hotel', 'Riad Atlas Marrakech', 'Traditional riad with a plunge pool, ten minutes'' walk from Jemaa el-Fnaa.', 'https://images.unsplash.com/photo-1597211833712-5e41faa202ea?auto=format&fit=crop&w=1600&q=80', 'Medina', 31.6295, -7.9811,
        4, 760, NULL, NULL, NULL, 4.7, 221,
        23.5, 3.8, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'marrakech'), 'hotel', 'Palmeraie Resort & Spa', 'Palm-grove resort with shuttle service toward the Grand Stade.', 'https://images.unsplash.com/photo-1582719508461-905c673771fd?auto=format&fit=crop&w=1600&q=80', 'Palmeraie', 31.6679, -7.9443,
        5, 1480, NULL, NULL, NULL, 4.6, 154,
        28.5, 8.5, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'marrakech'), 'restaurant', 'Nomad Souks', 'Modern Moroccan rooftop above the spice market — reserve for sunset.', 'https://images.unsplash.com/photo-1414235077428-338989a2e8c0?auto=format&fit=crop&w=1600&q=80', 'Rahba Lakdima', 31.6295, -7.9845,
        NULL, NULL, 'Moroccan', 180, NULL, 4.6, 302,
        23.4, 3.5, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'marrakech'), 'restaurant', 'Café Clock Marrakech', 'Storytelling nights, camel burgers and strong coffee near the Kasbah.', 'https://images.unsplash.com/photo-1445116572660-236099ec97a0?auto=format&fit=crop&w=1600&q=80', 'Kasbah', 31.6167, -7.988,
        NULL, NULL, 'Coffee', 85, NULL, 4.5, 189,
        22.0, 3.5, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'marrakech'), 'attraction', 'Jemaa el-Fnaa', 'The legendary main square — food carts, gnawa musicians and storytellers every evening.', 'https://thumb.wikimedia.org/wikipedia/commons/thumb/7/7a/Jamaa_El_Fna%2C_Marrakesh%2C_Morocco%2C_20250124_1804_7017.jpg/1280px-Jamaa_El_Fna%2C_Marrakesh%2C_Morocco%2C_20250124_1804_7017.jpg', 'Medina', 31.6258, -7.9891,
        NULL, NULL, NULL, NULL, NULL, 4.8, 720,
        23.0, 3.1, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'marrakech'), 'fan_zone', 'Marrakech Fan Park', 'Screens and street food under the Koutoubia minaret on every match night.', 'https://images.unsplash.com/photo-1492684223066-81342ee5ff30?auto=format&fit=crop&w=1600&q=80', 'Place Jemaa el-Fnaa', 31.6258, -7.9891,
        NULL, NULL, NULL, NULL, 1907251200000, 4.6, 92,
        23.0, 3.1, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'marrakech'), 'station', 'Marrakech Train Station', 'Grand terminus with direct Al Boraq and Atlas lines.', 'https://images.unsplash.com/photo-1474487548417-781cb71495f3?auto=format&fit=crop&w=1600&q=80', 'Av. Mohammed VI', 31.6295, -8.0216,
        NULL, NULL, NULL, NULL, NULL, 4.5, 88,
        23.1, NULL, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'tangier'), 'hotel', 'Continental Tangier', 'Historic harborfront hotel with terraces over the Strait of Gibraltar.', 'https://thumb.wikimedia.org/wikipedia/commons/thumb/d/dc/Hotel_Continental%2C_T%C3%A1nger%2C_Marruecos%2C_2015-12-11%2C_DD_25.JPG/1280px-Hotel_Continental%2C_T%C3%A1nger%2C_Marruecos%2C_2015-12-11%2C_DD_25.JPG', 'Port district', 35.7929, -5.8146,
        4, 690, NULL, NULL, NULL, 4.4, 117,
        12.0, 4.5, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'tangier'), 'hotel', 'Malabata Bay Rooms', 'Bright seaside rooms on the bay, a short ride from Ibn Batouta Stadium.', 'https://images.unsplash.com/photo-1520250497591-112f2f40a3f4?auto=format&fit=crop&w=1600&q=80', 'Malabata', 35.7621, -5.7766,
        3, 450, NULL, NULL, NULL, 4.2, 63,
        13.5, 6.1, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'tangier'), 'restaurant', 'Fishmarket Grill Tangier', 'Pick your fish, they grill it — harbor tables and quick service.', 'https://images.unsplash.com/photo-1504674900247-0877df9cc836?auto=format&fit=crop&w=1600&q=80', 'Port', 35.7894, -5.8132,
        NULL, NULL, 'Seafood', 130, NULL, 4.5, 205,
        11.8, 4.3, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'tangier'), 'restaurant', 'Café Hafa', 'Iconic 1921 terrace café stacked above the sea — mint tea and sunsets.', 'https://images.unsplash.com/photo-1442512595331-e89e73853f31?auto=format&fit=crop&w=1600&q=80', 'Marshan', 35.7892, -5.8168,
        NULL, NULL, 'Coffee', 25, NULL, 4.7, 415,
        11.5, 4.1, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'tangier'), 'attraction', 'Kasbah Museum & Lanes', 'The old kasbah''s palace, viewpoint terraces and whitewashed alleys.', 'https://images.unsplash.com/photo-1489749798305-4fea3ae63d43?auto=format&fit=crop&w=1600&q=80', 'Kasbah', 35.7864, -5.8129,
        NULL, NULL, NULL, NULL, NULL, 4.6, 266,
        11.7, 4.1, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'tangier'), 'fan_zone', 'Tangier Waterfront Fan Zone', 'Screens along the marina promenade with ferry views between matches.', 'https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=1600&q=80', 'Marina Bay', 35.7821, -5.8005,
        NULL, NULL, NULL, NULL, 1907337600000, 4.3, 47,
        12.4, 4.6, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'tangier'), 'station', 'Tanger Ville Station', 'Al Boraq terminus — under 2h30 from Casablanca at tournament speeds.', 'https://images.unsplash.com/photo-1474487548417-781cb71495f3?auto=format&fit=crop&w=1600&q=80', 'Bd Mohammed VI', 35.7595, -5.8437,
        NULL, NULL, NULL, NULL, NULL, 4.6, 79,
        7.7, NULL, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'agadir'), 'hotel', 'Beachfront Agadir Resort', 'Sea-view pools and direct beach access on the ten-kilometer bay.', 'https://images.unsplash.com/photo-1571003123894-1f0594d2b5d9?auto=format&fit=crop&w=1600&q=80', 'Secteur Balnéaire', 30.4123, -9.5982,
        5, 1250, NULL, NULL, NULL, 4.5, 173,
        6.7, 1.3, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'agadir'), 'hotel', 'Founty Garden Hotel', 'Mid-range gardens a tram stop from the stadium side of town.', 'https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?auto=format&fit=crop&w=1600&q=80', 'Founty', 30.3987, -9.5764,
        4, 620, NULL, NULL, NULL, 4.2, 71,
        4.1, 2.4, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'agadir'), 'restaurant', 'Anza Fish House', 'No-frills seafood institution north of the marina.', 'https://images.unsplash.com/photo-1559339352-11d035aa65de?auto=format&fit=crop&w=1600&q=80', 'Anza', 30.4424, -9.6142,
        NULL, NULL, 'Seafood', 110, NULL, 4.4, 134,
        10.1, 3.8, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'agadir'), 'restaurant', 'Sunset Shakshuka', 'All-day breakfast spot famous for its shakshuka and fresh orange juice.', 'https://images.unsplash.com/photo-1533089860892-a7c6f0a88666?auto=format&fit=crop&w=1600&q=80', 'Promenade', 30.4197, -9.6016,
        NULL, NULL, 'Breakfast', 55, NULL, 4.6, 148,
        7.5, 1.5, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'agadir'), 'attraction', 'Agadir Oufella Ruins', 'Hilltop fortress ruins with the best panorama over the bay — go before sunset.', 'https://images.unsplash.com/photo-1539020140153-e479b8c22e70?auto=format&fit=crop&w=1600&q=80', 'Agadir Oufella', 30.4245, -9.6103,
        NULL, NULL, NULL, NULL, NULL, 4.5, 158,
        8.5, 2.4, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'agadir'), 'fan_zone', 'Agadir Beach Fan Zone', 'Sand-between-your-toes match viewing right on the promenade.', 'https://images.unsplash.com/photo-1533174072545-7a4b6ad7a6c3?auto=format&fit=crop&w=1600&q=80', 'Plage d''Agadir', 30.4167, -9.5969,
        NULL, NULL, NULL, NULL, 1907424000000, 4.5, 55,
        6.9, 1.0, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'agadir'), 'station', 'Agadir Bus Hub', 'Regional CTM and intercity coaches to Essaouira, Marrakech and the south.', 'https://images.unsplash.com/photo-1474487548417-781cb71495f3?auto=format&fit=crop&w=1600&q=80', 'Bd du 20 Août', 30.4182, -9.5865,
        NULL, NULL, NULL, NULL, NULL, 4, 42,
        6.3, NULL, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'fez'), 'hotel', 'Riad Fes el-Bali', 'Restored 18th-century riad deep in the medina, with a rooftop over the tanneries.', 'https://thumb.wikimedia.org/wikipedia/commons/thumb/f/fe/Roof_of_a_Riad_in_the_madina_of_Fes_in_Morocco.jpg/1280px-Roof_of_a_Riad_in_the_madina_of_Fes_in_Morocco.jpg', 'Fes el-Bali', 34.0631, -4.9785,
        4, 880, NULL, NULL, NULL, 4.8, 164,
        10.6, 3.8, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'fez'), 'hotel', 'Ville Nouvelle Comfort Inn', 'Reliable modern rooms on the new-town side, easy taxi to the stadium.', 'https://images.unsplash.com/photo-1564501049412-61c2a3083791?auto=format&fit=crop&w=1600&q=80', 'Ville Nouvelle', 34.0331, -5.0003,
        3, 410, NULL, NULL, NULL, 4, 49,
        8.2, 0.6, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'fez'), 'restaurant', 'Dar Medina Fez', 'Family-run courtyard table serving the city''s best pastilla.', 'https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1600&q=80', 'Fes el-Bali', 34.0612, -4.9849,
        NULL, NULL, 'Traditional', 120, NULL, 4.7, 176,
        10.5, 3.2, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'fez'), 'restaurant', 'Bab Boujloud Grill', 'Skewers and harira by the Blue Gate — perfect before an evening kickoff.', 'https://images.unsplash.com/photo-1529042410759-befb1204b468?auto=format&fit=crop&w=1600&q=80', 'Bab Boujloud', 34.0645, -4.9762,
        NULL, NULL, 'Fast Food', 65, NULL, 4.3, 97,
        10.7, 4.0, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'fez'), 'attraction', 'Al-Attarine Madrasa', 'Zellige-tiled 14th-century Quranic school, the medina''s jewel box.', 'https://images.unsplash.com/photo-1597211833712-5e41faa202ea?auto=format&fit=crop&w=1600&q=80', 'Fes el-Bali', 34.0639, -4.9737,
        NULL, NULL, NULL, NULL, NULL, 4.7, 243,
        10.6, 4.1, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'fez'), 'fan_zone', 'Fez Medina Fan Zone', 'Screens at Bab Boujloud square with food carts from the medina.', 'https://images.unsplash.com/photo-1492684223066-81342ee5ff30?auto=format&fit=crop&w=1600&q=80', 'Bab Boujloud', 34.0645, -4.9762,
        NULL, NULL, NULL, NULL, 1907510400000, 4.4, 38,
        10.7, 4.0, 0);
INSERT INTO places (id, city_id, type, name, description, image, address, latitude, longitude,
                    stars, price_per_night, cuisine, avg_meal_price, starts_at, rating, review_count,
                    distance_to_stadium_km, distance_to_transit_km, creation_time)
VALUES (gen_random_uuid()::text, (SELECT id FROM cities WHERE slug = 'fez'), 'station', 'Fez Train Station', 'Direct connections to Rabat and Tangier on the northern line.', 'https://images.unsplash.com/photo-1474487548417-781cb71495f3?auto=format&fit=crop&w=1600&q=80', 'Av. Hassan II', 34.0372, -5.0046,
        NULL, NULL, NULL, NULL, NULL, 4.2, 53,
        8.8, NULL, 0);

-- -----------------------------------------------------------------------------
-- Community channels (city channels plus the global channels)
-- -----------------------------------------------------------------------------
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'casablanca-general', '#general', 'Say hello, find travel buddies, and ask anything about visiting.', 'city', 'general', (SELECT id FROM cities WHERE slug = 'casablanca'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'casablanca-hotels', '#hotels', 'Where is everyone staying? Share tips and warnings.', 'city', 'hotels', (SELECT id FROM cities WHERE slug = 'casablanca'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'casablanca-restaurants', '#restaurants', 'Best tables, quick bites and what''s open late.', 'city', 'restaurants', (SELECT id FROM cities WHERE slug = 'casablanca'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'casablanca-transport', '#transport', 'Getting to the stadium, trams, trains, taxis and match-day routes.', 'city', 'transport', (SELECT id FROM cities WHERE slug = 'casablanca'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'casablanca-matchday', '#matchday', 'Kick-off threads, predictions and live match chatter.', 'city', 'matchday', (SELECT id FROM cities WHERE slug = 'casablanca'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'casablanca-fan-zone', '#fan-zone', 'Fan zone meetups, events and after-match plans.', 'city', 'fan-zone', (SELECT id FROM cities WHERE slug = 'casablanca'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'rabat-general', '#general', 'Say hello, find travel buddies, and ask anything about visiting.', 'city', 'general', (SELECT id FROM cities WHERE slug = 'rabat'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'rabat-hotels', '#hotels', 'Where is everyone staying? Share tips and warnings.', 'city', 'hotels', (SELECT id FROM cities WHERE slug = 'rabat'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'rabat-restaurants', '#restaurants', 'Best tables, quick bites and what''s open late.', 'city', 'restaurants', (SELECT id FROM cities WHERE slug = 'rabat'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'rabat-transport', '#transport', 'Getting to the stadium, trams, trains, taxis and match-day routes.', 'city', 'transport', (SELECT id FROM cities WHERE slug = 'rabat'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'rabat-matchday', '#matchday', 'Kick-off threads, predictions and live match chatter.', 'city', 'matchday', (SELECT id FROM cities WHERE slug = 'rabat'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'rabat-fan-zone', '#fan-zone', 'Fan zone meetups, events and after-match plans.', 'city', 'fan-zone', (SELECT id FROM cities WHERE slug = 'rabat'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'marrakech-general', '#general', 'Say hello, find travel buddies, and ask anything about visiting.', 'city', 'general', (SELECT id FROM cities WHERE slug = 'marrakech'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'marrakech-hotels', '#hotels', 'Where is everyone staying? Share tips and warnings.', 'city', 'hotels', (SELECT id FROM cities WHERE slug = 'marrakech'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'marrakech-restaurants', '#restaurants', 'Best tables, quick bites and what''s open late.', 'city', 'restaurants', (SELECT id FROM cities WHERE slug = 'marrakech'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'marrakech-transport', '#transport', 'Getting to the stadium, trams, trains, taxis and match-day routes.', 'city', 'transport', (SELECT id FROM cities WHERE slug = 'marrakech'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'marrakech-matchday', '#matchday', 'Kick-off threads, predictions and live match chatter.', 'city', 'matchday', (SELECT id FROM cities WHERE slug = 'marrakech'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'marrakech-fan-zone', '#fan-zone', 'Fan zone meetups, events and after-match plans.', 'city', 'fan-zone', (SELECT id FROM cities WHERE slug = 'marrakech'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'tangier-general', '#general', 'Say hello, find travel buddies, and ask anything about visiting.', 'city', 'general', (SELECT id FROM cities WHERE slug = 'tangier'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'tangier-hotels', '#hotels', 'Where is everyone staying? Share tips and warnings.', 'city', 'hotels', (SELECT id FROM cities WHERE slug = 'tangier'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'tangier-restaurants', '#restaurants', 'Best tables, quick bites and what''s open late.', 'city', 'restaurants', (SELECT id FROM cities WHERE slug = 'tangier'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'tangier-transport', '#transport', 'Getting to the stadium, trams, trains, taxis and match-day routes.', 'city', 'transport', (SELECT id FROM cities WHERE slug = 'tangier'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'tangier-matchday', '#matchday', 'Kick-off threads, predictions and live match chatter.', 'city', 'matchday', (SELECT id FROM cities WHERE slug = 'tangier'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'tangier-fan-zone', '#fan-zone', 'Fan zone meetups, events and after-match plans.', 'city', 'fan-zone', (SELECT id FROM cities WHERE slug = 'tangier'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'agadir-general', '#general', 'Say hello, find travel buddies, and ask anything about visiting.', 'city', 'general', (SELECT id FROM cities WHERE slug = 'agadir'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'agadir-hotels', '#hotels', 'Where is everyone staying? Share tips and warnings.', 'city', 'hotels', (SELECT id FROM cities WHERE slug = 'agadir'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'agadir-restaurants', '#restaurants', 'Best tables, quick bites and what''s open late.', 'city', 'restaurants', (SELECT id FROM cities WHERE slug = 'agadir'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'agadir-transport', '#transport', 'Getting to the stadium, trams, trains, taxis and match-day routes.', 'city', 'transport', (SELECT id FROM cities WHERE slug = 'agadir'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'agadir-matchday', '#matchday', 'Kick-off threads, predictions and live match chatter.', 'city', 'matchday', (SELECT id FROM cities WHERE slug = 'agadir'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'agadir-fan-zone', '#fan-zone', 'Fan zone meetups, events and after-match plans.', 'city', 'fan-zone', (SELECT id FROM cities WHERE slug = 'agadir'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'fez-general', '#general', 'Say hello, find travel buddies, and ask anything about visiting.', 'city', 'general', (SELECT id FROM cities WHERE slug = 'fez'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'fez-hotels', '#hotels', 'Where is everyone staying? Share tips and warnings.', 'city', 'hotels', (SELECT id FROM cities WHERE slug = 'fez'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'fez-restaurants', '#restaurants', 'Best tables, quick bites and what''s open late.', 'city', 'restaurants', (SELECT id FROM cities WHERE slug = 'fez'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'fez-transport', '#transport', 'Getting to the stadium, trams, trains, taxis and match-day routes.', 'city', 'transport', (SELECT id FROM cities WHERE slug = 'fez'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'fez-matchday', '#matchday', 'Kick-off threads, predictions and live match chatter.', 'city', 'matchday', (SELECT id FROM cities WHERE slug = 'fez'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'fez-fan-zone', '#fan-zone', 'Fan zone meetups, events and after-match plans.', 'city', 'fan-zone', (SELECT id FROM cities WHERE slug = 'fez'), NULL, 0, 0);
INSERT INTO channels (id, slug, name, description, kind, topic, city_id, match_id, member_count, creation_time)
VALUES (gen_random_uuid()::text, 'global-lounge', '#world-cup-lounge', 'The all-Morocco lounge — travel between cities, ticket talk and everything tournament-wide.', 'global', 'general', NULL, NULL, 0, 0);

-- -----------------------------------------------------------------------------
-- Onboarding quiz
-- -----------------------------------------------------------------------------
INSERT INTO quiz_questions (id, order_index, category, prompt, options, correct_index, fact, context, creation_time)
VALUES (gen_random_uuid()::text, 0, 'Morocco', 'Morocco''s unforgettable 2022 run ended in which round?', '["Round of 16", "Quarter-finals", "Semi-finals", "The final"]', 2, 'Morocco became the first African — and the first Arab — nation to reach a World Cup semi-final.', NULL, 0);
INSERT INTO quiz_questions (id, order_index, category, prompt, options, correct_index, fact, context, creation_time)
VALUES (gen_random_uuid()::text, 1, 'Match results', 'Morocco beat Spain in the 2022 Round of 16. What was the final score?', '["Morocco 1–0", "Morocco 2–1", "0–0 — Morocco won on penalties", "1–1 — Morocco won on penalties"]', 2, 'Bono saved from Soler and Sarabia to seal a 3–0 shoot-out after a goalless 120 minutes.', NULL, 0);
INSERT INTO quiz_questions (id, order_index, category, prompt, options, correct_index, fact, context, creation_time)
VALUES (gen_random_uuid()::text, 2, 'Match results', 'Portugal vs Spain at the 2018 World Cup finished 3–3. Who scored a hat-trick?', '["Cristiano Ronaldo", "Diego Costa", "Isco", "Andrés Iniesta"]', 0, 'Ronaldo''s late free-kick rescued a point in one of the great group-stage games.', NULL, 0);
INSERT INTO quiz_questions (id, order_index, category, prompt, options, correct_index, fact, context, creation_time)
VALUES (gen_random_uuid()::text, 3, 'Match results', 'A scoreline reads 2–1. What does that tell you?', '["It finished level", "One team scored two, the other one", "Both teams scored two", "It went to penalties"]', 1, 'First number is the home team''s goals, second is the away team''s — so 2–1 is a win by one goal.', NULL, 0);
INSERT INTO quiz_questions (id, order_index, category, prompt, options, correct_index, fact, context, creation_time)
VALUES (gen_random_uuid()::text, 4, 'Host cities', 'Casablanca''s planned Grand Stade is designed to hold roughly how many fans?', '["45,000", "68,000", "93,000", "120,000"]', 2, 'At around 93,000 seats it is set to be the biggest stadium in Morocco and the centrepiece venue.', NULL, 0);
INSERT INTO quiz_questions (id, order_index, category, prompt, options, correct_index, fact, context, creation_time)
VALUES (gen_random_uuid()::text, 5, 'Host cities', 'Which host city is home to Fes el-Bali, the world''s largest car-free urban area?', '["Rabat", "Fez", "Tangier", "Agadir"]', 1, 'Fes el-Bali is a maze of thousands of lanes that no car can enter — donkeys still do the deliveries.', NULL, 0);
INSERT INTO quiz_questions (id, order_index, category, prompt, options, correct_index, fact, context, creation_time)
VALUES (gen_random_uuid()::text, 6, 'Host cities', 'Jemaa el-Fnaa fills with food stalls and storytellers every evening. Which city?', '["Casablanca", "Marrakech", "Fez", "Tangier"]', 1, 'UNESCO protects the square as intangible cultural heritage — the performance is the place itself.', NULL, 0);
INSERT INTO quiz_questions (id, order_index, category, prompt, options, correct_index, fact, context, creation_time)
VALUES (gen_random_uuid()::text, 7, 'Host cities', 'Tangier sits where which two bodies of water meet?', '["Mediterranean and Atlantic", "Atlantic and Indian Ocean", "Mediterranean and Red Sea", "Red Sea and Atlantic"]', 0, 'On a clear day you can see Spain across the Strait of Gibraltar from the Café Hafa terrace.', NULL, 0);
INSERT INTO quiz_questions (id, order_index, category, prompt, options, correct_index, fact, context, creation_time)
VALUES (gen_random_uuid()::text, 8, 'Morocco', 'In 1986 Morocco became the first African team to do what?', '["Win a World Cup match", "Reach the knockout rounds", "Beat Brazil", "Host the tournament"]', 1, 'They topped a group ahead of England, Poland and Portugal, then lost narrowly to West Germany.', NULL, 0);
INSERT INTO quiz_questions (id, order_index, category, prompt, options, correct_index, fact, context, creation_time)
VALUES (gen_random_uuid()::text, 9, 'Morocco', 'What is Morocco''s national team nicknamed?', '["The Atlas Lions", "The Desert Eagles", "The Berber Stars", "The Red Falcons"]', 0, 'The Atlas Lions — after the mountains that run across the country.', NULL, 0);
INSERT INTO quiz_questions (id, order_index, category, prompt, options, correct_index, fact, context, creation_time)
VALUES (gen_random_uuid()::text, 10, 'Morocco', 'How many Moroccan cities are lined up to host World Cup 2030 matches?', '["Four", "Five", "Six", "Eight"]', 2, 'Agadir, Casablanca, Fez, Marrakech, Rabat and Tangier — all six are in this guide.', NULL, 0);

-- Sanity: the demo dataset is only meaningful if all six host cities seeded.
DO $$
BEGIN
    IF (SELECT count(*) FROM cities) = 0 THEN
        RAISE EXCEPTION 'V3 seed did not insert any cities';
    END IF;
END $$;
