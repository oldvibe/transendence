-- Fill demo city images without replacing an image already configured by a user.
UPDATE cities
SET image_url = CASE slug
    WHEN 'casablanca' THEN '/assets/images/cities/casa1.jpeg'
    WHEN 'fes' THEN '/assets/images/cities/fes.jpeg'
    WHEN 'marrakech' THEN '/assets/images/cities/marrakech1.jpeg'
    WHEN 'rabat' THEN '/assets/images/cities/rabat1.jpeg'
    WHEN 'tangier' THEN '/assets/images/cities/tanger.jpeg'
END
WHERE image_url IS NULL
  AND slug IN ('casablanca', 'fes', 'marrakech', 'rabat', 'tangier');
