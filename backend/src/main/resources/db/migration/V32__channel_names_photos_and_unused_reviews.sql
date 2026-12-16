-- The reviews feature was removed from the code; nothing reads or writes this table.
DROP TABLE reviews;

-- NULL city ids counted as different, so two channels without a city could share a name.
-- The oldest channel keeps its name; later ones get the start of their id added.
UPDATE community_channels c
SET name = left(c.name, 71) || ' ' || left(c.id::text, 8)
FROM (
    SELECT id, row_number() OVER (PARTITION BY name ORDER BY created_at, id) AS position
    FROM community_channels
    WHERE city_id IS NULL
) ranked
WHERE ranked.id = c.id AND ranked.position > 1;

ALTER TABLE community_channels DROP CONSTRAINT uq_community_channel_name_city;
ALTER TABLE community_channels
    ADD CONSTRAINT uq_community_channel_name_city UNIQUE NULLS NOT DISTINCT (name, city_id);

-- City photos with a known author and licence replace the ones of unknown origin.
UPDATE cities SET image_url = '/assets/images/cities/agadir-port.webp' WHERE image_url = '/assets/images/cities/agadir.jpeg';
UPDATE cities SET image_url = '/assets/images/cities/fes-chouara-tannery.webp' WHERE image_url = '/assets/images/cities/fes.jpeg';
UPDATE cities SET image_url = '/assets/images/cities/rabat-hassan-tower.webp' WHERE image_url = '/assets/images/cities/rabat1.jpeg';
