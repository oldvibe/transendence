-- V30: replace invented catalog data with verified records (docs/data-quality/).
--
-- V3 seeded illustrative hotels, restaurants, places and transport. Their
-- coordinates, prices, ratings and distances were invented, and V7 copied each
-- name into its address. This migration:
--   * corrects in place (same id) every row that is a real establishment;
--   * hides (listed = false) rows that could not be verified. They are not
--     deleted, so a trip that already saved one keeps its item;
--   * adds real establishments from OpenStreetMap (ODbL), checked on 2026-12-15;
--   * clears prices and ratings, for which there is no source;
--   * stores the real stadium position and recomputes straight-line distances;
--   * marks the seeded fixtures as demo: FIFA has not published the schedule.

-- ---------------------------------------------------------------- schema --
ALTER TABLE cities
    ADD COLUMN stadium_lat NUMERIC(9,6),
    ADD COLUMN stadium_lon NUMERIC(9,6),
    ADD COLUMN stadium_status TEXT,
    ADD CONSTRAINT ck_cities_stadium_position CHECK (
        (stadium_lat IS NULL AND stadium_lon IS NULL)
        OR (stadium_lat BETWEEN -90 AND 90 AND stadium_lon BETWEEN -180 AND 180)),
    ADD CONSTRAINT ck_cities_stadium_status CHECK (stadium_status IN ('OPERATIONAL', 'UNDER_CONSTRUCTION'));

ALTER TABLE matches ADD COLUMN demo BOOLEAN NOT NULL DEFAULT false;

ALTER TABLE hotels
    ADD COLUMN listed BOOLEAN NOT NULL DEFAULT true,
    ALTER COLUMN price_per_night DROP NOT NULL,
    ALTER COLUMN address DROP NOT NULL;
ALTER TABLE restaurants
    ADD COLUMN listed BOOLEAN NOT NULL DEFAULT true,
    ALTER COLUMN price_level DROP NOT NULL,
    ALTER COLUMN address DROP NOT NULL;
ALTER TABLE places ADD COLUMN listed BOOLEAN NOT NULL DEFAULT true;
ALTER TABLE transport
    ADD COLUMN listed BOOLEAN NOT NULL DEFAULT true,
    ALTER COLUMN duration_min DROP NOT NULL;

-- ---------------------------------------------------------------- cities --
UPDATE cities SET stadium_name = 'Grand Stade Hassan II', stadium_capacity = 115000, stadium_status = 'UNDER_CONSTRUCTION',
    stadium_lat = 33.678196, stadium_lon = -7.273658,
    description = 'Morocco''s largest city and economic capital, on the Atlantic coast. Its stadium is being built in El Mansouria, Benslimane province.', updated_at = now()
WHERE id = '00000000-0000-4000-8000-101000100000';
UPDATE catalog_translations SET stadium_name = 'Grand Stade Hassan II', description = 'La plus grande ville et capitale économique du Maroc, sur la côte atlantique. Son stade est en construction à El Mansouria, dans la province de Benslimane.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-101000100000' AND language = 'fr';
UPDATE catalog_translations SET stadium_name = 'ملعب الحسن الثاني الكبير', description = 'أكبر مدن المغرب وعاصمته الاقتصادية على ساحل الأطلسي. يُبنى ملعبها في المنصورية بإقليم بنسليمان.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-101000100000' AND language = 'ar';
UPDATE cities SET stadium_name = 'Prince Moulay Abdellah Stadium', stadium_capacity = 68700, stadium_status = 'OPERATIONAL',
    stadium_lat = 33.959861, stadium_lon = -6.889111,
    description = 'Morocco''s capital, on the Atlantic at the mouth of the Bou Regreg. The Hassan Tower and the Kasbah of the Udayas are among its landmarks.', updated_at = now()
WHERE id = '00000000-0000-4000-8000-102000100000';
UPDATE catalog_translations SET stadium_name = 'Stade Prince Moulay Abdellah', description = 'Capitale du Maroc, sur l''Atlantique, à l''embouchure du Bouregreg. La tour Hassan et la kasbah des Oudayas comptent parmi ses monuments.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-102000100000' AND language = 'fr';
UPDATE catalog_translations SET stadium_name = 'ملعب الأمير مولاي عبد الله', description = 'عاصمة المغرب على الأطلسي عند مصب نهر أبي رقراق. من معالمها صومعة حسان وقصبة الأوداية.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-102000100000' AND language = 'ar';
UPDATE cities SET stadium_name = 'Grand Stade de Marrakech', stadium_capacity = 45240, stadium_status = 'OPERATIONAL',
    stadium_lat = 31.70701, stadium_lon = -7.980396,
    description = 'The red city, known for Jemaa el-Fnaa, the Koutoubia Mosque and the souks of its medina.', updated_at = now()
WHERE id = '00000000-0000-4000-8000-103000100000';
UPDATE catalog_translations SET stadium_name = 'Grand Stade de Marrakech', description = 'La ville rouge, connue pour la place Jemaa el-Fna, la Koutoubia et les souks de sa médina.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-103000100000' AND language = 'fr';
UPDATE catalog_translations SET stadium_name = 'الملعب الكبير لمراكش', description = 'المدينة الحمراء، تشتهر بساحة جامع الفنا وجامع الكتبية وأسواق مدينتها العتيقة.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-103000100000' AND language = 'ar';
UPDATE cities SET stadium_name = 'Fez Sports Complex', stadium_capacity = NULL, stadium_status = 'OPERATIONAL',
    stadium_lat = 34.002638, stadium_lon = -4.970113,
    description = 'Former imperial capital with a vast medina, the University of al-Qarawiyyin and traditional tanneries.', updated_at = now()
WHERE id = '00000000-0000-4000-8000-104000100000';
UPDATE catalog_translations SET stadium_name = 'Complexe sportif de Fès', description = 'Ancienne capitale impériale avec une vaste médina, l''université Al Quaraouiyine et des tanneries traditionnelles.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-104000100000' AND language = 'fr';
UPDATE catalog_translations SET stadium_name = 'المركب الرياضي بفاس', description = 'عاصمة إمبراطورية سابقة بمدينة عتيقة واسعة وجامعة القرويين ودباغات تقليدية.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-104000100000' AND language = 'ar';
UPDATE cities SET stadium_name = 'Grand Stade de Tanger (Ibn Batouta)', stadium_capacity = 75000, stadium_status = 'OPERATIONAL',
    stadium_lat = 35.741143, stadium_lon = -5.858542,
    description = 'Port city on the Strait of Gibraltar, where the Atlantic meets the Mediterranean.', updated_at = now()
WHERE id = '00000000-0000-4000-8000-105000100000';
UPDATE catalog_translations SET stadium_name = 'Grand Stade de Tanger (Ibn Batouta)', description = 'Ville portuaire sur le détroit de Gibraltar, entre l''Atlantique et la Méditerranée.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-105000100000' AND language = 'fr';
UPDATE catalog_translations SET stadium_name = 'ملعب طنجة الكبير (ابن بطوطة)', description = 'مدينة ساحلية على مضيق جبل طارق حيث يلتقي الأطلسي بالمتوسط.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-105000100000' AND language = 'ar';
UPDATE cities SET stadium_name = 'Grand Stade d''Agadir (Adrar)', stadium_capacity = 43500, stadium_status = 'OPERATIONAL',
    stadium_lat = 30.42752, stadium_lon = -9.540181,
    description = 'Seaside city in the Souss region, with a long sandy bay below the Agadir Oufella hill.', updated_at = now()
WHERE id = '00000000-0000-4000-8000-106000100000';
UPDATE catalog_translations SET stadium_name = 'Grand Stade d''Agadir (Adrar)', description = 'Ville balnéaire du Souss, avec une longue baie de sable au pied de la colline d''Agadir Oufella.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-106000100000' AND language = 'fr';
UPDATE catalog_translations SET stadium_name = 'ملعب أكادير الكبير (أدرار)', description = 'مدينة ساحلية في منطقة سوس بخليج رملي طويل تحت تل أكادير أوفلا.', updated_at = now()
WHERE resource_type = 'CITY' AND resource_id = '00000000-0000-4000-8000-106000100000' AND language = 'ar';

-- These three pictures did not show the real city. A picture set by hand is kept.
UPDATE cities SET image_url = '/assets/images/cities/casablanca-skyline.webp' WHERE id = '00000000-0000-4000-8000-101000100000' AND image_url = '/assets/images/cities/casa1.jpeg';
UPDATE cities SET image_url = '/assets/images/cities/marrakech-jemaa-el-fnaa.webp' WHERE id = '00000000-0000-4000-8000-103000100000' AND image_url = '/assets/images/cities/marrakech1.jpeg';
UPDATE cities SET image_url = '/assets/images/cities/tangier-port.webp' WHERE id = '00000000-0000-4000-8000-105000100000' AND image_url = '/assets/images/cities/tanger.jpeg';

-- --------------------------------------------------------------- matches --
UPDATE matches SET demo = true, group_code = NULL, updated_at = now() WHERE match_code LIKE 'WC30-M%';

INSERT INTO catalog_translations (resource_type, resource_id, language, name, created_at, updated_at) VALUES
('TEAM', '00000000-0000-4000-8000-700000000001', 'fr', 'Maroc', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000001', 'ar', 'المغرب', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000002', 'fr', 'Pays-Bas', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000002', 'ar', 'هولندا', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000003', 'fr', 'Argentine', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000003', 'ar', 'الأرجنتين', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000004', 'fr', 'France', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000004', 'ar', 'فرنسا', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000005', 'fr', 'Angleterre', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000005', 'ar', 'إنجلترا', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000006', 'fr', 'États-Unis', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000006', 'ar', 'الولايات المتحدة', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000007', 'fr', 'Espagne', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000007', 'ar', 'إسبانيا', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000008', 'fr', 'Brésil', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000008', 'ar', 'البرازيل', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000009', 'fr', 'Croatie', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000009', 'ar', 'كرواتيا', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000010', 'fr', 'Allemagne', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000010', 'ar', 'ألمانيا', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000011', 'fr', 'Portugal', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000011', 'ar', 'البرتغال', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000012', 'fr', 'Sénégal', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000012', 'ar', 'السنغال', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000013', 'fr', 'Uruguay', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000013', 'ar', 'الأوروغواي', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000014', 'fr', 'Japon', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000014', 'ar', 'اليابان', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000015', 'fr', 'Nigeria', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000015', 'ar', 'نيجيريا', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000016', 'fr', 'Belgique', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000016', 'ar', 'بلجيكا', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000017', 'fr', 'Égypte', now(), now()),
('TEAM', '00000000-0000-4000-8000-700000000017', 'ar', 'مصر', now(), now())
ON CONFLICT (resource_type, resource_id, language) DO NOTHING;

-- --------------------------------------------- hide every seeded row first --
-- The rows verified below are listed again when they are corrected.
UPDATE hotels SET listed = false, price_per_night = NULL, rating_avg = NULL, rating_count = 0, stars = NULL, address = NULL, description = NULL WHERE id::text LIKE '00000000-0000-4000-8000-3%';
UPDATE restaurants SET listed = false, price_level = NULL, rating_avg = NULL, rating_count = 0, address = NULL, description = NULL WHERE id::text LIKE '00000000-0000-4000-8000-4%';
UPDATE places SET listed = false, description = NULL WHERE id::text LIKE '00000000-0000-4000-8000-6%';
UPDATE transport SET listed = false, price = NULL, duration_min = NULL, description = NULL WHERE id::text LIKE '00000000-0000-4000-8000-5%';
DELETE FROM catalog_translations
WHERE resource_type IN ('HOTEL', 'RESTAURANT', 'PLACE', 'TRANSPORT') AND resource_id::text LIKE '00000000-0000-4000-8000-%';

-- --------------------------------------------------------- hotels --
UPDATE hotels SET listed = true, name = 'Riad Kalaa', type = 'RIAD', stars = NULL, address = 'Zanqat Sidi Qacem, Médina',
    latitude = 34.027892, longitude = -6.837525, updated_at = now() WHERE id = '00000000-0000-4000-8000-320002000000';
UPDATE hotels SET listed = true, name = 'La Tour Hassan Palace', type = 'HOTEL', stars = NULL, address = '14 Avenue Chellah',
    latitude = 34.019635, longitude = -6.829844, updated_at = now() WHERE id = '00000000-0000-4000-8000-320005000000';
UPDATE hotels SET listed = true, name = 'Riad Yasmine', type = 'RIAD', stars = NULL, address = '209 Rue Ank Jemel, Médina',
    latitude = 31.635697, longitude = -7.989585, updated_at = now() WHERE id = '00000000-0000-4000-8000-330002000000';
UPDATE hotels SET listed = true, name = 'Palais Faraj', type = 'HOTEL', stars = 5, address = '16-18 Avenue de l''Unesco',
    latitude = 34.057496, longitude = -4.97609, updated_at = now() WHERE id = '00000000-0000-4000-8000-340001000000';
UPDATE hotels SET listed = true, name = 'Riad Le Calife', type = 'RIAD', stars = NULL, address = 'Derb Ourbia, Oued Zitoun, Fès-Médina',
    latitude = 34.059916, longitude = -4.970949, updated_at = now() WHERE id = '00000000-0000-4000-8000-340002000000';
UPDATE hotels SET listed = true, name = 'Hôtel Zalagh Parc Palace', type = 'HOTEL', stars = NULL, address = 'El Mariniyine',
    latitude = 34.052244, longitude = -5.032349, updated_at = now() WHERE id = '00000000-0000-4000-8000-340005000000';
UPDATE hotels SET listed = true, name = 'Hotel Continental', type = 'HOTEL', stars = NULL, address = '36 Rue Dar Baroud',
    latitude = 35.787519, longitude = -5.809523, updated_at = now() WHERE id = '00000000-0000-4000-8000-350001000000';
UPDATE hotels SET listed = true, name = 'Tangier Kasbah Hostel', type = 'HOSTEL', stars = NULL, address = '17 Rue Sidi Khalil',
    latitude = 35.787859, longitude = -5.812366, updated_at = now() WHERE id = '00000000-0000-4000-8000-350004000000';
UPDATE hotels SET listed = true, name = 'Riad Villa Blanche', type = 'RIAD', stars = NULL, address = '50 Baie des Palmiers, Cité Founty',
    latitude = 30.389913, longitude = -9.594137, updated_at = now() WHERE id = '00000000-0000-4000-8000-360002000000';
UPDATE hotels SET listed = true, name = 'Appart Hôtel Founty Beach', type = 'APARTMENT', stars = NULL, address = 'Avenue Abdelkrim El Khatib, Founty',
    latitude = 30.401724, longitude = -9.588938, updated_at = now() WHERE id = '00000000-0000-4000-8000-360003000000';
INSERT INTO hotels (id, city_id, name, latitude, longitude, type, stars, address, distance_km, created_at, updated_at) VALUES
('00000000-0000-4000-8000-310101000000', '00000000-0000-4000-8000-101000100000', 'Hyatt Regency Casablanca', 33.596087, -7.618828, 'HOTEL', 5, 'Place des Nations Unies', 0, now(), now()),
('00000000-0000-4000-8000-310102000000', '00000000-0000-4000-8000-101000100000', 'Novotel Casablanca City Center', 33.598419, -7.613782, 'HOTEL', 4, 'Rue Sidi Belyout', 0, now(), now()),
('00000000-0000-4000-8000-310103000000', '00000000-0000-4000-8000-101000100000', 'Barceló Casablanca', 33.591096, -7.635382, 'HOTEL', 4, '139 Boulevard d''Anfa', 0, now(), now()),
('00000000-0000-4000-8000-310104000000', '00000000-0000-4000-8000-101000100000', 'Le Casablanca Hotel', 33.588657, -7.64777, 'HOTEL', 5, '19 Avenue Moulay Rachid', 0, now(), now()),
('00000000-0000-4000-8000-310105000000', '00000000-0000-4000-8000-101000100000', 'ibis Casablanca City Center', 33.598617, -7.613284, 'HOTEL', 3, 'Rue Sidi Belyout', 0, now(), now()),
('00000000-0000-4000-8000-310106000000', '00000000-0000-4000-8000-101000100000', 'Aparthotel Adagio Premium Casablanca City Center', 33.585386, -7.644214, 'APARTMENT', NULL, 'Boulevard Bir Anzarane', 0, now(), now()),
('00000000-0000-4000-8000-310107000000', '00000000-0000-4000-8000-101000100000', 'Youth Hostel International Casablanca', 33.600353, -7.617292, 'HOSTEL', NULL, 'Boulevard des Almohades', 0, now(), now()),
('00000000-0000-4000-8000-320101000000', '00000000-0000-4000-8000-102000100000', 'Le Pietri Urban Hotel', 34.016238, -6.83221, 'HOTEL', NULL, '4 Rue Tobrouk', 0, now(), now()),
('00000000-0000-4000-8000-320102000000', '00000000-0000-4000-8000-102000100000', 'Hôtel Rihab', 34.020686, -6.827192, 'HOTEL', NULL, '45 Avenue Moulay Ismail', 0, now(), now()),
('00000000-0000-4000-8000-320103000000', '00000000-0000-4000-8000-102000100000', 'ONOMO Hôtel Rabat Médina', 34.020052, -6.834714, 'HOTEL', NULL, '2 Rue Gandhi', 0, now(), now()),
('00000000-0000-4000-8000-320104000000', '00000000-0000-4000-8000-102000100000', 'Riad L''Alcazar', 34.027159, -6.840476, 'RIAD', NULL, '4 Impasse Benabdellah, Médina', 0, now(), now()),
('00000000-0000-4000-8000-330101000000', '00000000-0000-4000-8000-103000100000', 'La Mamounia', 31.621383, -7.997442, 'HOTEL', NULL, 'Avenue Houman El Fetouaki', 0, now(), now()),
('00000000-0000-4000-8000-330102000000', '00000000-0000-4000-8000-103000100000', 'Hotel Riu Tikida Garden', 31.651526, -7.979616, 'HOTEL', 4, 'Route des Jardins de la Palmeraie', 0, now(), now()),
('00000000-0000-4000-8000-330103000000', '00000000-0000-4000-8000-103000100000', 'Park Hyatt Marrakech', 31.591308, -7.936284, 'HOTEL', 5, 'Al Maaden', 0, now(), now()),
('00000000-0000-4000-8000-330104000000', '00000000-0000-4000-8000-103000100000', 'Riad Dar Zaman', 31.635828, -7.99101, 'RIAD', NULL, '29 Derb Bouelilou, Médina', 0, now(), now()),
('00000000-0000-4000-8000-330105000000', '00000000-0000-4000-8000-103000100000', 'Riad Bilkis', 31.633914, -7.996387, 'RIAD', NULL, '117 Derb Jdid, Bab Doukkala', 0, now(), now()),
('00000000-0000-4000-8000-330106000000', '00000000-0000-4000-8000-103000100000', 'Stork Marrakech Luxury Hostel', 31.61889, -7.984002, 'HOSTEL', NULL, '113 Rue de Berrima, Médina', 0, now(), now()),
('00000000-0000-4000-8000-340101000000', '00000000-0000-4000-8000-104000100000', 'Funky Fes', 34.058028, -4.974378, 'HOSTEL', NULL, '60 Arset Lamdelssi, Fès-Médina', 0, now(), now()),
('00000000-0000-4000-8000-340102000000', '00000000-0000-4000-8000-104000100000', 'Riad Layalina Fès', 34.06509, -4.981275, 'RIAD', NULL, '10 bis Derb El Miter, Fès-Médina', 0, now(), now()),
('00000000-0000-4000-8000-350101000000', '00000000-0000-4000-8000-105000100000', 'Hilton Tanger City Center', 35.772907, -5.786061, 'HOTEL', 5, 'Place du Maghreb Arabe', 0, now(), now()),
('00000000-0000-4000-8000-350102000000', '00000000-0000-4000-8000-105000100000', 'Hilton Garden Inn Tanger City Center', 35.773986, -5.78726, 'HOTEL', 4, 'Place du Maghreb Arabe', 0, now(), now()),
('00000000-0000-4000-8000-350103000000', '00000000-0000-4000-8000-105000100000', 'La Tangerina', 35.789007, -5.813607, 'HOTEL', NULL, '19 Rue Riad Sultan, Kasbah', 0, now(), now()),
('00000000-0000-4000-8000-350104000000', '00000000-0000-4000-8000-105000100000', 'Rembrandt Hôtel', 35.779916, -5.808452, 'HOTEL', NULL, 'Rue Jabha Al Wataniya', 0, now(), now()),
('00000000-0000-4000-8000-360101000000', '00000000-0000-4000-8000-106000100000', 'Iberostar Waves Founty Beach', 30.396726, -9.597228, 'HOTEL', 4, 'Chemin des Dunes, Founty', 0, now(), now()),
('00000000-0000-4000-8000-360102000000', '00000000-0000-4000-8000-106000100000', 'Hotel Riu Palace Tikida Agadir', 30.407955, -9.600393, 'HOTEL', 5, 'Chemin des Dunes', 0, now(), now()),
('00000000-0000-4000-8000-360103000000', '00000000-0000-4000-8000-106000100000', 'Hotel Riu Tikida Dunas', 30.398953, -9.598629, 'HOTEL', 4, 'Chemin des Dunes, Founty', 0, now(), now()),
('00000000-0000-4000-8000-360104000000', '00000000-0000-4000-8000-106000100000', 'The View Agadir', 30.415524, -9.603529, 'HOTEL', 5, 'Boulevard du 20 Août', 0, now(), now()),
('00000000-0000-4000-8000-360105000000', '00000000-0000-4000-8000-106000100000', 'Zephyr Agadir', 30.400604, -9.587777, 'HOTEL', NULL, 'Lot 9, Secteur H, Founty', 0, now(), now())
ON CONFLICT (id) DO NOTHING;

-- --------------------------------------------------------- restaurants --
UPDATE restaurants SET listed = true, name = 'Dar Dada', cuisine = 'MOROCCAN', address = 'Boulevard Sour Jdid, Ancienne Médina',
    latitude = 33.60414, longitude = -7.621635, updated_at = now() WHERE id = '00000000-0000-4000-8000-410001000000';
UPDATE restaurants SET listed = true, name = 'Le Cabestan', cuisine = 'MEDITERRANEAN', address = '90 Boulevard de la Corniche, El Hank',
    latitude = 33.608026, longitude = -7.65533, updated_at = now() WHERE id = '00000000-0000-4000-8000-410002000000';
UPDATE restaurants SET listed = true, name = 'Al-Mounia', cuisine = 'MOROCCAN', address = '95 Rue du Prince Moulay Abdellah',
    latitude = 33.590922, longitude = -7.616441, updated_at = now() WHERE id = '00000000-0000-4000-8000-410004000000';
UPDATE restaurants SET listed = true, name = 'La Bavaroise', cuisine = 'INTERNATIONAL', address = 'Rue Allal Ben Abdellah',
    latitude = 33.595213, longitude = -7.611326, updated_at = now() WHERE id = '00000000-0000-4000-8000-410005000000';
UPDATE restaurants SET listed = true, name = 'Dar Zaki', cuisine = 'MOROCCAN', address = '23 Zanqat El Kharazine, Médina',
    latitude = 34.026728, longitude = -6.83392, updated_at = now() WHERE id = '00000000-0000-4000-8000-420001000000';
UPDATE restaurants SET listed = true, name = 'Yamal Acham', cuisine = 'INTERNATIONAL', address = 'Avenue Fal Ould Oumeir, Agdal',
    latitude = 34.002465, longitude = -6.850923, updated_at = now() WHERE id = '00000000-0000-4000-8000-420004000000';
UPDATE restaurants SET listed = true, name = 'Dar Yacout', cuisine = 'MOROCCAN', address = '79 Derb Sidi Ahmed Soussi, Bab Doukkala',
    latitude = 31.636567, longitude = -7.99348, updated_at = now() WHERE id = '00000000-0000-4000-8000-430001000000';
UPDATE restaurants SET listed = true, name = 'Café Clock', cuisine = 'MOROCCAN', address = '224 Derb Chtouka, Kasbah',
    latitude = 31.613028, longitude = -7.987289, updated_at = now() WHERE id = '00000000-0000-4000-8000-430002000000';
UPDATE restaurants SET listed = true, name = 'The Ruined Garden', cuisine = 'MOROCCAN', address = '15 Derb Idrissi, Fès-Médina',
    latitude = 34.062095, longitude = -4.977465, updated_at = now() WHERE id = '00000000-0000-4000-8000-440004000000';
UPDATE restaurants SET listed = true, name = 'Le Saveur du Poisson', cuisine = 'SEAFOOD', address = 'Rue Oualili',
    latitude = 35.782555, longitude = -5.812568, updated_at = now() WHERE id = '00000000-0000-4000-8000-450001000000';
UPDATE restaurants SET listed = true, name = 'Dar Naji', cuisine = 'MOROCCAN', address = 'Rue Segelmassa',
    latitude = 35.771716, longitude = -5.80545, updated_at = now() WHERE id = '00000000-0000-4000-8000-450004000000';
UPDATE restaurants SET listed = true, name = 'El Tangerino', cuisine = 'INTERNATIONAL', address = 'Avenue Mohammed VI',
    latitude = 35.777272, longitude = -5.798929, updated_at = now() WHERE id = '00000000-0000-4000-8000-450005000000';
UPDATE restaurants SET listed = true, name = 'Le Dôme', cuisine = 'MOROCCAN', address = 'Boulevard Hassan II',
    latitude = 30.421178, longitude = -9.600233, updated_at = now() WHERE id = '00000000-0000-4000-8000-460001000000';
INSERT INTO restaurants (id, city_id, name, latitude, longitude, cuisine, address, distance_km, created_at, updated_at) VALUES
('00000000-0000-4000-8000-410101000000', '00000000-0000-4000-8000-101000100000', 'Rick''s Café', 33.604995, -7.620406, 'MEDITERRANEAN', '248 Boulevard Sour Jdid', 0, now(), now()),
('00000000-0000-4000-8000-410102000000', '00000000-0000-4000-8000-101000100000', 'La Sqala', 33.602848, -7.619212, 'MOROCCAN', 'Boulevard des Almohades', 0, now(), now()),
('00000000-0000-4000-8000-410103000000', '00000000-0000-4000-8000-101000100000', 'Luigi', 33.588236, -7.639845, 'INTERNATIONAL', 'Rue Ibnou Yaala Al Ifrani', 0, now(), now()),
('00000000-0000-4000-8000-420101000000', '00000000-0000-4000-8000-102000100000', 'Dinarjat', 34.028163, -6.837645, 'MOROCCAN', 'Rue El Jirari, Médina', 0, now(), now()),
('00000000-0000-4000-8000-420102000000', '00000000-0000-4000-8000-102000100000', 'Ty Potes', 34.017204, -6.831875, 'INTERNATIONAL', '11 Rue Ghafsa', 0, now(), now()),
('00000000-0000-4000-8000-420103000000', '00000000-0000-4000-8000-102000100000', 'Dar Naji', 34.021833, -6.841928, 'MOROCCAN', 'Avenue Jazirat Al Arab', 0, now(), now()),
('00000000-0000-4000-8000-420104000000', '00000000-0000-4000-8000-102000100000', 'El Bahia', 34.0226, -6.837612, 'MOROCCAN', 'Avenue Hassan II', 0, now(), now()),
('00000000-0000-4000-8000-430101000000', '00000000-0000-4000-8000-103000100000', 'Al Fassia', 31.635992, -8.013364, 'MOROCCAN', '55 Boulevard Mohammed Zerktouni, Guéliz', 0, now(), now()),
('00000000-0000-4000-8000-430102000000', '00000000-0000-4000-8000-103000100000', 'Naranj', 31.624537, -7.985213, 'INTERNATIONAL', '84 Rue Riad Zitoun El Jedid, Médina', 0, now(), now()),
('00000000-0000-4000-8000-430103000000', '00000000-0000-4000-8000-103000100000', 'La Terrasse du Jardin', 31.636063, -7.996762, 'MOROCCAN', 'Rue El Gza, Bab Doukkala', 0, now(), now()),
('00000000-0000-4000-8000-430104000000', '00000000-0000-4000-8000-103000100000', 'Le Foundouk', 31.631923, -7.9849, 'MOROCCAN', '55 Rue du Souk des Fassis, Médina', 0, now(), now()),
('00000000-0000-4000-8000-430105000000', '00000000-0000-4000-8000-103000100000', 'Pepe Nero', 31.625273, -7.983912, 'INTERNATIONAL', '17 Derb Cherkaoui, Médina', 0, now(), now()),
('00000000-0000-4000-8000-440101000000', '00000000-0000-4000-8000-104000100000', 'Café Clock', 34.062336, -4.983307, 'MOROCCAN', '7 Derb Magana, Fès-Médina', 0, now(), now()),
('00000000-0000-4000-8000-440102000000', '00000000-0000-4000-8000-104000100000', 'Le Tarbouche', 34.063924, -4.980901, 'INTERNATIONAL', '43 Rue Talaâ Kbira, Fès-Médina', 0, now(), now()),
('00000000-0000-4000-8000-440103000000', '00000000-0000-4000-8000-104000100000', 'Restaurant Nagham Café', 34.061327, -4.983795, 'MOROCCAN', '48 Place de Bab Boujloud, Fès-Médina', 0, now(), now()),
('00000000-0000-4000-8000-450101000000', '00000000-0000-4000-8000-105000100000', 'El Morocco Club', 35.788788, -5.814493, 'MOROCCAN', 'Place du Tabor, Kasbah', 0, now(), now()),
('00000000-0000-4000-8000-450102000000', '00000000-0000-4000-8000-105000100000', 'La Terraza de la Medina', 35.787815, -5.812007, 'INTERNATIONAL', 'Rue Bab El Assa, Médina', 0, now(), now()),
('00000000-0000-4000-8000-450103000000', '00000000-0000-4000-8000-105000100000', 'Abou Tayssir', 35.786471, -5.813484, 'INTERNATIONAL', 'Rue d''Italie', 0, now(), now()),
('00000000-0000-4000-8000-460101000000', '00000000-0000-4000-8000-106000100000', 'Buddha-Bar Agadir', 30.415254, -9.6026, 'INTERNATIONAL', 'Boulevard du 20 Août', 0, now(), now()),
('00000000-0000-4000-8000-460102000000', '00000000-0000-4000-8000-106000100000', 'Café Restaurant Ibtissam', 30.424476, -9.593195, 'MOROCCAN', '1 Rue El Mahdi Ibn Toumert, Talborjt', 0, now(), now()),
('00000000-0000-4000-8000-460103000000', '00000000-0000-4000-8000-106000100000', 'Étoile d''Agadir', 30.424403, -9.593281, 'MOROCCAN', 'Rue El Mahdi Ibn Toumert, Talborjt', 0, now(), now())
ON CONFLICT (id) DO NOTHING;

-- ---------------------------------------------------------------- places --
UPDATE places SET listed = true, name = 'Hassan II Mosque', description = 'Large mosque built partly over the Atlantic, completed in 1993.', address = 'Boulevard Sidi Mohammed Ben Abdellah',
    latitude = 33.608227, longitude = -7.632399, updated_at = now() WHERE id = '00000000-0000-4000-8000-610001000000';
UPDATE places SET listed = true, name = 'Casa-Voyageurs Station', description = 'Main railway station and southern terminus of the Al Boraq high-speed line.', address = 'Parvis de la Gare',
    latitude = 33.590357, longitude = -7.589664, updated_at = now() WHERE id = '00000000-0000-4000-8000-610004000000';
UPDATE places SET listed = true, name = 'Hassan Tower', description = 'Minaret of an unfinished 12th-century mosque.', address = 'Avenue Mohamed Al Yazidi',
    latitude = 34.024135, longitude = -6.822788, updated_at = now() WHERE id = '00000000-0000-4000-8000-620001000000';
UPDATE places SET listed = true, name = 'Rabat-Agdal Station', description = 'Railway station served by Al Boraq high-speed trains.', address = 'Avenue Hassan II',
    latitude = 34.00107, longitude = -6.85754, updated_at = now() WHERE id = '00000000-0000-4000-8000-620004000000';
UPDATE places SET listed = true, name = 'Jemaa el-Fnaa', description = 'Main square of the medina, known for its storytellers, musicians and food stalls.', address = NULL,
    latitude = 31.62585, longitude = -7.989239, updated_at = now() WHERE id = '00000000-0000-4000-8000-630001000000';
UPDATE places SET listed = true, name = 'Jardin Majorelle', description = 'Botanical garden created by the painter Jacques Majorelle.', address = 'Rue Yves Saint Laurent, Guéliz',
    latitude = 31.641368, longitude = -8.002916, updated_at = now() WHERE id = '00000000-0000-4000-8000-630002000000';
UPDATE places SET listed = true, name = 'Marrakech Railway Station', description = 'Railway station in the Guéliz district.', address = 'Place de la Gare, Guéliz',
    latitude = 31.630429, longitude = -8.017673, updated_at = now() WHERE id = '00000000-0000-4000-8000-630004000000';
UPDATE places SET listed = true, name = 'Chouara Tannery', description = 'Traditional leather tannery in the medina of Fez.', address = 'Fès-Médina',
    latitude = 34.065918, longitude = -4.970992, updated_at = now() WHERE id = '00000000-0000-4000-8000-640001000000';
UPDATE places SET listed = true, name = 'Bou Inania Madrasa', description = '14th-century Marinid madrasa.', address = 'Rue Talâa Saghira',
    latitude = 34.062251, longitude = -4.982693, updated_at = now() WHERE id = '00000000-0000-4000-8000-640002000000';
UPDATE places SET listed = true, name = 'Fez Railway Station', description = 'Main railway station, in the new town.', address = 'Avenue des Sports',
    latitude = 34.047243, longitude = -5.005276, updated_at = now() WHERE id = '00000000-0000-4000-8000-640004000000';
UPDATE places SET listed = true, name = 'Kasbah Museum', description = 'Museum of Mediterranean cultures in the former sultan’s palace.', address = 'Kasbah',
    latitude = 35.788326, longitude = -5.81254, updated_at = now() WHERE id = '00000000-0000-4000-8000-650001000000';
UPDATE places SET listed = true, name = 'Tanger-Ville Station', description = 'Northern terminus of the Al Boraq high-speed line.', address = NULL,
    latitude = 35.77007, longitude = -5.785003, updated_at = now() WHERE id = '00000000-0000-4000-8000-650004000000';
UPDATE places SET listed = true, name = 'Kasbah of Agadir Oufella', description = 'Hilltop fortress ruins overlooking the bay.', address = NULL,
    latitude = 30.42974, longitude = -9.624762, updated_at = now() WHERE id = '00000000-0000-4000-8000-660001000000';
UPDATE places SET listed = true, name = 'Agadir Bus Station', description = 'Intercity bus station.', address = 'Avenue Abderrahim Bouabid',
    latitude = 30.41645, longitude = -9.565688, updated_at = now() WHERE id = '00000000-0000-4000-8000-660004000000';
INSERT INTO places (id, city_id, name, description, latitude, longitude, type, address, created_at, updated_at) VALUES
('00000000-0000-4000-8000-610101000000', '00000000-0000-4000-8000-101000100000', 'Casa-Port Station', 'Railway station next to the port and the old medina.', 33.599382, -7.612313, 'STATION', NULL, now(), now()),
('00000000-0000-4000-8000-610102000000', '00000000-0000-4000-8000-101000100000', 'Mohammed V Square', 'Central square surrounded by public buildings from the early 20th century.', 33.591638, -7.619841, 'ATTRACTION', NULL, now(), now()),
('00000000-0000-4000-8000-610103000000', '00000000-0000-4000-8000-101000100000', 'Villa des Arts', 'Contemporary art museum in a 1930s villa.', 33.586425, -7.629555, 'ATTRACTION', NULL, now(), now()),
('00000000-0000-4000-8000-620101000000', '00000000-0000-4000-8000-102000100000', 'Rabat-Ville Station', 'Railway station in the city centre.', 34.016023, -6.836955, 'STATION', 'Avenue Mohammed V', now(), now()),
('00000000-0000-4000-8000-620102000000', '00000000-0000-4000-8000-102000100000', 'Kasbah of the Udayas', 'Walled historic quarter above the mouth of the Bou Regreg.', 34.031657, -6.835848, 'ATTRACTION', NULL, now(), now()),
('00000000-0000-4000-8000-620103000000', '00000000-0000-4000-8000-102000100000', 'Chellah', 'Walled archaeological site with Roman and Marinid remains.', 34.006374, -6.820782, 'ATTRACTION', NULL, now(), now()),
('00000000-0000-4000-8000-620104000000', '00000000-0000-4000-8000-102000100000', 'Mohammed VI Museum of Modern and Contemporary Art', 'National museum of modern and contemporary art.', 34.015231, -6.832881, 'ATTRACTION', '2 Avenue Moulay Al Hassan', now(), now()),
('00000000-0000-4000-8000-630101000000', '00000000-0000-4000-8000-103000100000', 'Koutoubia Mosque', '12th-century Almohad mosque and landmark of the city.', 31.623751, -7.993358, 'ATTRACTION', NULL, now(), now()),
('00000000-0000-4000-8000-630102000000', '00000000-0000-4000-8000-103000100000', 'Bahia Palace', '19th-century palace with courtyards and gardens.', 31.621637, -7.98203, 'ATTRACTION', '5 Rue Riad Zitoun El Jedid', now(), now()),
('00000000-0000-4000-8000-630103000000', '00000000-0000-4000-8000-103000100000', 'Saadian Tombs', 'Royal necropolis of the Saadian dynasty.', 31.617255, -7.98853, 'ATTRACTION', 'Rue de la Kasbah', now(), now()),
('00000000-0000-4000-8000-640101000000', '00000000-0000-4000-8000-104000100000', 'Bab Boujloud', 'Monumental gate at the western entrance to the medina.', 34.061699, -4.984019, 'ATTRACTION', NULL, now(), now()),
('00000000-0000-4000-8000-640102000000', '00000000-0000-4000-8000-104000100000', 'Borj Nord', '16th-century fort that houses an arms museum.', 34.06727, -4.98489, 'ATTRACTION', NULL, now(), now()),
('00000000-0000-4000-8000-650101000000', '00000000-0000-4000-8000-105000100000', 'Tangier American Legation', 'Museum and cultural centre in the former American legation.', 35.783863, -5.810884, 'ATTRACTION', '8 Rue d''Amérique', now(), now()),
('00000000-0000-4000-8000-650102000000', '00000000-0000-4000-8000-105000100000', 'Grand Socco', 'Square between the medina and the new town, officially Place du 9 Avril 1947.', 35.784298, -5.813082, 'ATTRACTION', NULL, now(), now()),
('00000000-0000-4000-8000-660101000000', '00000000-0000-4000-8000-106000100000', 'Souk El Had', 'Large covered market.', 30.41251, -9.57975, 'ATTRACTION', 'Rue Oued N''Fiss', now(), now()),
('00000000-0000-4000-8000-660102000000', '00000000-0000-4000-8000-106000100000', 'Museum of Amazigh Culture', 'Museum of Amazigh heritage and crafts.', 30.416041, -9.597133, 'ATTRACTION', NULL, now(), now())
ON CONFLICT (id) DO NOTHING;

-- ------------------------------------------------------------- transport --
UPDATE transport SET listed = true, name = 'Casablanca Tramway T1', description = 'Tram line between Sidi Moumen and Lissasfa. Single ticket price, card included.', line_name = 'T1',
    from_area = 'Sidi Moumen', to_area = 'Lissasfa', price = 8, latitude = NULL, longitude = NULL, updated_at = now() WHERE id = '00000000-0000-4000-8000-510001000000';
UPDATE transport SET listed = true, name = 'Petit taxi Casablanca', description = 'Red city taxis. The fare is metered.', line_name = NULL,
    from_area = 'Casablanca', to_area = 'Casablanca', price = NULL, latitude = NULL, longitude = NULL, updated_at = now() WHERE id = '00000000-0000-4000-8000-510003000000';
UPDATE transport SET listed = true, name = 'Rabat-Salé Tramway Line 2', description = 'Tram line between Salé and the Yacoub Al Mansour district. Single ticket price.', line_name = 'T2',
    from_area = 'Hôpital Moulay Abdellah (Salé)', to_area = 'Yacoub Al Mansour', price = 7, latitude = NULL, longitude = NULL, updated_at = now() WHERE id = '00000000-0000-4000-8000-520001000000';
UPDATE transport SET listed = true, name = 'Petit taxi Rabat', description = 'Blue city taxis. The fare is metered.', line_name = NULL,
    from_area = 'Rabat', to_area = 'Rabat', price = NULL, latitude = NULL, longitude = NULL, updated_at = now() WHERE id = '00000000-0000-4000-8000-520003000000';
UPDATE transport SET listed = true, name = 'Petit taxi Marrakech', description = 'City taxis for trips inside Marrakech.', line_name = NULL,
    from_area = 'Marrakech', to_area = 'Marrakech', price = NULL, latitude = NULL, longitude = NULL, updated_at = now() WHERE id = '00000000-0000-4000-8000-530002000000';
UPDATE transport SET listed = true, name = 'Petit taxi Fez', description = 'City taxis for trips inside Fez.', line_name = NULL,
    from_area = 'Fez', to_area = 'Fez', price = NULL, latitude = NULL, longitude = NULL, updated_at = now() WHERE id = '00000000-0000-4000-8000-540002000000';
UPDATE transport SET listed = true, name = 'Al Boraq high-speed train', description = 'High-speed train to Kenitra, Rabat-Agdal and Casa-Voyageurs.', line_name = 'Al Boraq',
    from_area = 'Tanger-Ville', to_area = 'Casa-Voyageurs', price = NULL, latitude = 35.77007, longitude = -5.785003, updated_at = now() WHERE id = '00000000-0000-4000-8000-550001000000';
UPDATE transport SET listed = true, name = 'Petit taxi Tangier', description = 'Light blue city taxis with a yellow stripe.', line_name = NULL,
    from_area = 'Tangier', to_area = 'Tangier', price = NULL, latitude = NULL, longitude = NULL, updated_at = now() WHERE id = '00000000-0000-4000-8000-550003000000';
UPDATE transport SET listed = true, name = 'Grand taxi Agadir', description = 'Shared taxis between Agadir and nearby towns.', line_name = NULL,
    from_area = 'Agadir', to_area = 'Nearby towns', price = NULL, latitude = NULL, longitude = NULL, updated_at = now() WHERE id = '00000000-0000-4000-8000-560002000000';
INSERT INTO transport (id, city_id, name, description, latitude, longitude, mode, line_name, from_area, to_area, price, created_at, updated_at) VALUES
('00000000-0000-4000-8000-510101000000', '00000000-0000-4000-8000-101000100000', 'Mohammed V Airport train', 'ONCF shuttle train between Casablanca and Mohammed V Airport.', 33.590357, -7.589664, 'TRAIN', 'TNR', 'Casa-Voyageurs', 'Mohammed V Airport', NULL, now(), now())
ON CONFLICT (id) DO NOTHING;

INSERT INTO catalog_translations (resource_type, resource_id, language, name, description, created_at, updated_at) VALUES
('PLACE', '00000000-0000-4000-8000-610001000000', 'fr', 'Mosquée Hassan-II', 'Grande mosquée bâtie en partie sur l''Atlantique, achevée en 1993.', now(), now()),
('PLACE', '00000000-0000-4000-8000-610001000000', 'ar', 'مسجد الحسن الثاني', 'مسجد كبير شُيّد جزء منه فوق مياه المحيط الأطلسي واكتمل بناؤه سنة 1993.', now(), now()),
('PLACE', '00000000-0000-4000-8000-610004000000', 'fr', 'Gare Casa-Voyageurs', 'Gare principale et terminus sud de la ligne à grande vitesse Al Boraq.', now(), now()),
('PLACE', '00000000-0000-4000-8000-610004000000', 'ar', 'محطة الدار البيضاء المسافرين', 'محطة القطار الرئيسية ونهاية خط البراق فائق السرعة جنوباً.', now(), now()),
('PLACE', '00000000-0000-4000-8000-610101000000', 'fr', 'Gare Casa-Port', 'Gare située près du port et de l''ancienne médina.', now(), now()),
('PLACE', '00000000-0000-4000-8000-610101000000', 'ar', 'محطة الدار البيضاء الميناء', 'محطة قطار قرب الميناء والمدينة القديمة.', now(), now()),
('PLACE', '00000000-0000-4000-8000-610102000000', 'fr', 'Place Mohammed V', 'Place centrale entourée de bâtiments publics du début du XXe siècle.', now(), now()),
('PLACE', '00000000-0000-4000-8000-610102000000', 'ar', 'ساحة محمد الخامس', 'ساحة مركزية تحيط بها مبانٍ عمومية من أوائل القرن العشرين.', now(), now()),
('PLACE', '00000000-0000-4000-8000-610103000000', 'fr', 'Villa des Arts', 'Musée d''art contemporain installé dans une villa des années 1930.', now(), now()),
('PLACE', '00000000-0000-4000-8000-610103000000', 'ar', 'فيلا الفنون', 'متحف للفن المعاصر داخل فيلا من ثلاثينيات القرن العشرين.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620001000000', 'fr', 'Tour Hassan', 'Minaret d''une mosquée inachevée du XIIe siècle.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620001000000', 'ar', 'صومعة حسان', 'صومعة مسجد لم يكتمل بناؤه من القرن الثاني عشر.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620004000000', 'fr', 'Gare Rabat-Agdal', 'Gare desservie par les trains à grande vitesse Al Boraq.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620004000000', 'ar', 'محطة الرباط أكدال', 'محطة قطار تتوقف بها قطارات البراق فائقة السرعة.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620101000000', 'fr', 'Gare Rabat-Ville', 'Gare du centre-ville.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620101000000', 'ar', 'محطة الرباط المدينة', 'محطة القطار في وسط المدينة.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620102000000', 'fr', 'Kasbah des Oudayas', 'Quartier historique fortifié dominant l''embouchure du Bouregreg.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620102000000', 'ar', 'قصبة الأوداية', 'حي تاريخي محصّن يطل على مصب نهر أبي رقراق.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620103000000', 'fr', 'Chellah', 'Site archéologique fortifié aux vestiges romains et mérinides.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620103000000', 'ar', 'شالة', 'موقع أثري مسوّر يضم آثاراً رومانية ومرينية.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620104000000', 'fr', 'Musée Mohammed VI d''art moderne et contemporain', 'Musée national d''art moderne et contemporain.', now(), now()),
('PLACE', '00000000-0000-4000-8000-620104000000', 'ar', 'متحف محمد السادس للفن الحديث والمعاصر', 'متحف وطني للفن الحديث والمعاصر.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630001000000', 'fr', 'Jemaa el-Fna', 'Place principale de la médina, connue pour ses conteurs, musiciens et stands de nourriture.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630001000000', 'ar', 'ساحة جامع الفنا', 'الساحة الرئيسية للمدينة العتيقة، تشتهر بالحكواتيين والموسيقيين وأكشاك الطعام.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630002000000', 'fr', 'Jardin Majorelle', 'Jardin botanique créé par le peintre Jacques Majorelle.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630002000000', 'ar', 'حديقة ماجوريل', 'حديقة نباتية أنشأها الرسام جاك ماجوريل.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630004000000', 'fr', 'Gare de Marrakech', 'Gare ferroviaire du quartier de Guéliz.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630004000000', 'ar', 'محطة قطار مراكش', 'محطة القطار في حي جليز.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630101000000', 'fr', 'Mosquée de la Koutoubia', 'Mosquée almohade du XIIe siècle, emblème de la ville.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630101000000', 'ar', 'جامع الكتبية', 'مسجد موحدي من القرن الثاني عشر ومن أبرز معالم المدينة.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630102000000', 'fr', 'Palais de la Bahia', 'Palais du XIXe siècle avec cours et jardins.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630102000000', 'ar', 'قصر الباهية', 'قصر من القرن التاسع عشر بأفنية وحدائق.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630103000000', 'fr', 'Tombeaux saadiens', 'Nécropole royale de la dynastie saadienne.', now(), now()),
('PLACE', '00000000-0000-4000-8000-630103000000', 'ar', 'قبور السعديين', 'مقبرة ملكية للدولة السعدية.', now(), now()),
('PLACE', '00000000-0000-4000-8000-640001000000', 'fr', 'Tannerie Chouara', 'Tannerie traditionnelle de la médina de Fès.', now(), now()),
('PLACE', '00000000-0000-4000-8000-640001000000', 'ar', 'دباغة شوارة', 'دباغة تقليدية للجلود في مدينة فاس العتيقة.', now(), now()),
('PLACE', '00000000-0000-4000-8000-640002000000', 'fr', 'Médersa Bou Inania', 'Médersa mérinide du XIVe siècle.', now(), now()),
('PLACE', '00000000-0000-4000-8000-640002000000', 'ar', 'المدرسة البوعنانية', 'مدرسة مرينية من القرن الرابع عشر.', now(), now()),
('PLACE', '00000000-0000-4000-8000-640004000000', 'fr', 'Gare de Fès', 'Gare principale, dans la ville nouvelle.', now(), now()),
('PLACE', '00000000-0000-4000-8000-640004000000', 'ar', 'محطة قطار فاس', 'محطة القطار الرئيسية في المدينة الجديدة.', now(), now()),
('PLACE', '00000000-0000-4000-8000-640101000000', 'fr', 'Bab Boujloud', 'Porte monumentale à l''entrée ouest de la médina.', now(), now()),
('PLACE', '00000000-0000-4000-8000-640101000000', 'ar', 'باب بوجلود', 'باب أثري عند المدخل الغربي للمدينة العتيقة.', now(), now()),
('PLACE', '00000000-0000-4000-8000-640102000000', 'fr', 'Borj Nord', 'Fort du XVIe siècle qui abrite un musée des armes.', now(), now()),
('PLACE', '00000000-0000-4000-8000-640102000000', 'ar', 'البرج الشمالي', 'حصن من القرن السادس عشر يضم متحفاً للأسلحة.', now(), now()),
('PLACE', '00000000-0000-4000-8000-650001000000', 'fr', 'Musée de la Kasbah', 'Musée des cultures méditerranéennes, dans l''ancien palais du sultan.', now(), now()),
('PLACE', '00000000-0000-4000-8000-650001000000', 'ar', 'متحف القصبة', 'متحف الثقافات المتوسطية في قصر السلطان السابق.', now(), now()),
('PLACE', '00000000-0000-4000-8000-650004000000', 'fr', 'Gare Tanger-Ville', 'Terminus nord de la ligne à grande vitesse Al Boraq.', now(), now()),
('PLACE', '00000000-0000-4000-8000-650004000000', 'ar', 'محطة طنجة المدينة', 'نهاية خط البراق فائق السرعة شمالاً.', now(), now()),
('PLACE', '00000000-0000-4000-8000-650101000000', 'fr', 'Légation américaine de Tanger', 'Musée et centre culturel dans l''ancienne légation américaine.', now(), now()),
('PLACE', '00000000-0000-4000-8000-650101000000', 'ar', 'المفوضية الأمريكية بطنجة', 'متحف ومركز ثقافي في مقر المفوضية الأمريكية السابق.', now(), now()),
('PLACE', '00000000-0000-4000-8000-650102000000', 'fr', 'Grand Socco', 'Place entre la médina et la ville nouvelle, officiellement place du 9-Avril-1947.', now(), now()),
('PLACE', '00000000-0000-4000-8000-650102000000', 'ar', 'السوق الكبير', 'ساحة بين المدينة العتيقة والمدينة الجديدة، اسمها الرسمي ساحة 9 أبريل 1947.', now(), now()),
('PLACE', '00000000-0000-4000-8000-660001000000', 'fr', 'Kasbah d''Agadir Oufella', 'Ruines d’une forteresse dominant la baie.', now(), now()),
('PLACE', '00000000-0000-4000-8000-660001000000', 'ar', 'قصبة أكادير أوفلا', 'أطلال حصن على قمة تل يطل على الخليج.', now(), now()),
('PLACE', '00000000-0000-4000-8000-660004000000', 'fr', 'Gare routière d''Agadir', 'Gare routière interurbaine.', now(), now()),
('PLACE', '00000000-0000-4000-8000-660004000000', 'ar', 'المحطة الطرقية لأكادير', 'محطة الحافلات بين المدن.', now(), now()),
('PLACE', '00000000-0000-4000-8000-660101000000', 'fr', 'Souk El Had', 'Grand marché couvert.', now(), now()),
('PLACE', '00000000-0000-4000-8000-660101000000', 'ar', 'سوق الأحد', 'سوق كبير مسقوف.', now(), now()),
('PLACE', '00000000-0000-4000-8000-660102000000', 'fr', 'Musée de la culture amazighe', 'Musée du patrimoine et de l''artisanat amazighs.', now(), now()),
('PLACE', '00000000-0000-4000-8000-660102000000', 'ar', 'متحف الثقافة الأمازيغية', 'متحف للتراث والصناعات التقليدية الأمازيغية.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-510001000000', 'fr', 'Tramway de Casablanca T1', 'Ligne de tram entre Sidi Moumen et Lissasfa. Prix du ticket unitaire, support compris.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-510001000000', 'ar', 'ترامواي الدار البيضاء T1', 'خط ترام بين سيدي مومن وليساسفة. ثمن التذكرة الواحدة شاملاً البطاقة.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-510003000000', 'fr', 'Petit taxi de Casablanca', 'Taxis urbains rouges. Le prix est indiqué au compteur.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-510003000000', 'ar', 'طاكسي صغير بالدار البيضاء', 'سيارات أجرة حمراء داخل المدينة. الثمن حسب العداد.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-510101000000', 'fr', 'Train de l’aéroport Mohammed-V', 'Navette ferroviaire de l''ONCF entre Casablanca et l''aéroport Mohammed-V.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-510101000000', 'ar', 'قطار مطار محمد الخامس', 'قطار مكوكي للمكتب الوطني للسكك الحديدية بين الدار البيضاء ومطار محمد الخامس.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-520001000000', 'fr', 'Tramway Rabat-Salé ligne 2', 'Ligne de tram entre Salé et le quartier Yacoub Al Mansour. Prix du ticket unitaire.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-520001000000', 'ar', 'ترامواي الرباط سلا الخط 2', 'خط ترام بين سلا وحي يعقوب المنصور. ثمن التذكرة الواحدة.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-520003000000', 'fr', 'Petit taxi de Rabat', 'Taxis urbains bleus. Le prix est indiqué au compteur.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-520003000000', 'ar', 'طاكسي صغير بالرباط', 'سيارات أجرة زرقاء داخل المدينة. الثمن حسب العداد.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-530002000000', 'fr', 'Petit taxi de Marrakech', 'Taxis urbains pour les trajets dans Marrakech.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-530002000000', 'ar', 'طاكسي صغير بمراكش', 'سيارات أجرة للتنقل داخل مراكش.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-540002000000', 'fr', 'Petit taxi de Fès', 'Taxis urbains pour les trajets dans Fès.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-540002000000', 'ar', 'طاكسي صغير بفاس', 'سيارات أجرة للتنقل داخل فاس.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-550001000000', 'fr', 'Train à grande vitesse Al Boraq', 'Train à grande vitesse vers Kénitra, Rabat-Agdal et Casa-Voyageurs.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-550001000000', 'ar', 'قطار البراق فائق السرعة', 'قطار فائق السرعة نحو القنيطرة والرباط أكدال والدار البيضاء المسافرين.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-550003000000', 'fr', 'Petit taxi de Tanger', 'Taxis urbains bleu clair à bande jaune.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-550003000000', 'ar', 'طاكسي صغير بطنجة', 'سيارات أجرة زرقاء فاتحة بشريط أصفر.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-560002000000', 'fr', 'Grand taxi d’Agadir', 'Taxis collectifs entre Agadir et les villes voisines.', now(), now()),
('TRANSPORT', '00000000-0000-4000-8000-560002000000', 'ar', 'طاكسي كبير بأكادير', 'سيارات أجرة جماعية بين أكادير والمدن المجاورة.', now(), now())
ON CONFLICT (resource_type, resource_id, language) DO NOTHING;

-- ------------------------------ straight-line distances to the stadium (km) --
UPDATE hotels item SET distance_km = round((12742 * asin(sqrt(
        power(sin(radians(c.stadium_lat - item.latitude) / 2), 2)
        + cos(radians(item.latitude)) * cos(radians(c.stadium_lat))
        * power(sin(radians(c.stadium_lon - item.longitude) / 2), 2))))::numeric, 2)
FROM cities c WHERE c.id = item.city_id AND c.stadium_lat IS NOT NULL;
UPDATE restaurants item SET distance_km = round((12742 * asin(sqrt(
        power(sin(radians(c.stadium_lat - item.latitude) / 2), 2)
        + cos(radians(item.latitude)) * cos(radians(c.stadium_lat))
        * power(sin(radians(c.stadium_lon - item.longitude) / 2), 2))))::numeric, 2)
FROM cities c WHERE c.id = item.city_id AND c.stadium_lat IS NOT NULL;
