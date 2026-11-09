-- Curated translations for V3's demonstrative catalog rows only. This does
-- not fabricate translations for pre-existing/production records: records
-- without a row retain their English source fields by the documented fallback.

INSERT INTO catalog_translations
        (resource_type, resource_id, language, name, description, stadium_name, created_at, updated_at)
VALUES
    ('CITY', '00000000-0000-4000-8000-101000100000', 'fr', 'Casablanca',
        'La plus grande ville et capitale économique du Maroc — corniche atlantique, centre Art déco et le plus grand stade du tournoi.',
        'Grand Stade de Casablanca', now(), now()),
    ('CITY', '00000000-0000-4000-8000-101000100000', 'ar', 'الدار البيضاء',
        'أكبر مدن المغرب وعاصمته الاقتصادية، وتجمع بين كورنيش الأطلسي ووسط آرت ديكو وأكبر ملعب في البطولة.',
        'الملعب الكبير للدار البيضاء', now(), now()),
    ('CITY', '00000000-0000-4000-8000-102000100000', 'fr', 'Rabat',
        'La capitale administrative, avec la tour Hassan et des liaisons de tram faciles vers les sites des matchs.',
        'Stade Prince Moulay Abdellah', now(), now()),
    ('CITY', '00000000-0000-4000-8000-102000100000', 'ar', 'الرباط',
        'العاصمة الإدارية، وتضم صومعة حسان وروابط ترام سهلة إلى ملاعب المباريات.',
        'ملعب الأمير مولاي عبد الله', now(), now()),
    ('CITY', '00000000-0000-4000-8000-103000100000', 'fr', 'Marrakech', NULL,
        'Grand Stade de Marrakech', now(), now()),
    ('CITY', '00000000-0000-4000-8000-103000100000', 'ar', 'مراكش', NULL,
        'الملعب الكبير لمراكش', now(), now()),
    ('CITY', '00000000-0000-4000-8000-104000100000', 'fr', 'Fès', NULL,
        'Stade de Fès', now(), now()),
    ('CITY', '00000000-0000-4000-8000-104000100000', 'ar', 'فاس', NULL,
        'ملعب فاس', now(), now()),
    ('CITY', '00000000-0000-4000-8000-105000100000', 'fr', 'Tanger', NULL,
        'Stade Ibn Battouta', now(), now()),
    ('CITY', '00000000-0000-4000-8000-105000100000', 'ar', 'طنجة', NULL,
        'ملعب ابن بطوطة', now(), now()),
    ('CITY', '00000000-0000-4000-8000-106000100000', 'fr', 'Agadir', NULL,
        'Grand Stade d''Agadir', now(), now()),
    ('CITY', '00000000-0000-4000-8000-106000100000', 'ar', 'أكادير', NULL,
        'الملعب الكبير لأكادير', now(), now())
ON CONFLICT (resource_type, resource_id, language) DO NOTHING;

INSERT INTO catalog_translations
        (resource_type, resource_id, language, name, description, cuisine, created_at, updated_at)
VALUES
    ('HOTEL', '00000000-0000-4000-8000-310001000000', 'fr', 'Hôtel Atlas Al Manzah',
        'Hôtel moderne quatre étoiles près de la corniche.', NULL, now(), now()),
    ('HOTEL', '00000000-0000-4000-8000-310001000000', 'ar', 'فندق أطلس المنزه',
        'فندق عصري من أربع نجوم قرب الكورنيش.', NULL, now(), now()),
    ('RESTAURANT', '00000000-0000-4000-8000-410001000000', 'fr', 'Dar Dada',
        'Tagines marocains préparés comme à la maison.', 'Marocaine', now(), now()),
    ('RESTAURANT', '00000000-0000-4000-8000-410001000000', 'ar', 'دار دادا',
        'طواجن مغربية منزلية.', 'مغربية', now(), now())
ON CONFLICT (resource_type, resource_id, language) DO NOTHING;

INSERT INTO catalog_translations
        (resource_type, resource_id, language, name, description, line_name, from_area, to_area, created_at, updated_at)
VALUES
    ('TRANSPORT', '00000000-0000-4000-8000-510001000000', 'fr', 'Tramway de Casablanca T1',
        'Ligne de tram directe vers le stade.', 'T1', 'Centre-ville', 'Grand Stade', now(), now()),
    ('TRANSPORT', '00000000-0000-4000-8000-510001000000', 'ar', 'ترامواي الدار البيضاء T1',
        'خط ترام مباشر إلى الملعب.', 'T1', 'وسط المدينة', 'الملعب الكبير', now(), now())
ON CONFLICT (resource_type, resource_id, language) DO NOTHING;

INSERT INTO catalog_translations
        (resource_type, resource_id, language, name, description, created_at, updated_at)
VALUES
    ('PLACE', '00000000-0000-4000-8000-610001000000', 'fr', 'Mosquée Hassan-II',
        'Mosquée au bord de l''océan avec le plus haut minaret du monde.', now(), now()),
    ('PLACE', '00000000-0000-4000-8000-610001000000', 'ar', 'مسجد الحسن الثاني',
        'مسجد على المحيط يضم أعلى مئذنة في العالم.', now(), now())
ON CONFLICT (resource_type, resource_id, language) DO NOTHING;
