-- ============================================================
-- Add poster_url column to movies table
-- ============================================================
ALTER TABLE movies ADD COLUMN poster_url VARCHAR(500) NULL AFTER release_date;

-- ── UPDATE MOVIES WITH POSTER URLs (TMDB image CDN) ─────────
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/eE0ZgXxHYH7FSCYw3lVq6qMCnyy.jpg'  WHERE id = 1;  -- Pushpa 2
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/fMf2VZdMOOmyf0KcTWAyVFLzCJf.jpg'  WHERE id = 2;  -- Kalki 2898 AD
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/6o3s9Sxq2qFJzXxEdqXxCxFTW8W.jpg'  WHERE id = 3;  -- Salaar
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/7DHUpmYrKEtJzqTqT65q6CFuCGn.jpg'  WHERE id = 4;  -- Devara
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/n2v1OYllxZQJxOY5FB1G7KXTqRg.jpg'  WHERE id = 5;  -- RRR
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/xR5R0NVKE0XqF7mcDG3UAh09qBT.jpg'  WHERE id = 6;  -- Baahubali 2
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/gRaQjrFu7CLN6l5UydSn7R1QmAR.jpg'  WHERE id = 7;  -- Animal
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/8D2SgBbIVtnN1W7PCLB8twrJMPt.jpg'  WHERE id = 8;  -- Jawan
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/8cdWjvZQUExUUTzyp4t6EDMubfO.jpg'  WHERE id = 9;  -- Deadpool & Wolverine
UPDATE movies SET poster_url = 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/1pdfLvkbY9ohJlCjQH2CZjjYVvJ.jpg'  WHERE id = 10; -- Dune: Part Two

-- ============================================================
-- Verify with:
--   SELECT id, title, poster_url FROM movies;
-- ============================================================
