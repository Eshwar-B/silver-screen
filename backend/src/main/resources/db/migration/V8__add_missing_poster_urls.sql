-- ============================================================
-- V8: Add missing poster_url for movies 13-16 (newer inserts)
-- ============================================================

-- Use placeholder images from TMDB or Unsplash for movies lacking posters
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/placeholder.jpg' WHERE id = 13 AND (poster_url IS NULL OR poster_url = '');
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/placeholder.jpg' WHERE id = 14 AND (poster_url IS NULL OR poster_url = '');
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/placeholder.jpg' WHERE id = 15 AND (poster_url IS NULL OR poster_url = '');
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/placeholder.jpg' WHERE id = 16 AND (poster_url IS NULL OR poster_url = '');

-- Verify
-- SELECT id, title, poster_url FROM movies WHERE id BETWEEN 13 AND 16;

-- ============================================================
