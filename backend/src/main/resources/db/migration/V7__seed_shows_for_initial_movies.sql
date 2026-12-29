-- V7: Seed shows for initial movies (IDs 1-16) for demonstration
INSERT IGNORE INTO shows (movie_id, screen_id, show_start_time, show_end_time, base_price, status)
SELECT m.id, s.id,
  CONCAT(CURDATE() + INTERVAL 1 DAY, ' 10:00:00'),
  CONCAT(CURDATE() + INTERVAL 1 DAY, ' 13:00:00'),
  150.00,
  'SCHEDULED'
FROM movies m
JOIN screens s ON s.id BETWEEN 9 AND 12 -- use first few screens
WHERE m.id BETWEEN 1 AND 16;

-- Add two more shows per day for each
INSERT IGNORE INTO shows (movie_id, screen_id, show_start_time, show_end_time, base_price, status)
SELECT m.id, s.id,
  CONCAT(CURDATE() + INTERVAL 1 DAY, ' 14:00:00'),
  CONCAT(CURDATE() + INTERVAL 1 DAY, ' 17:00:00'),
  180.00,
  'SCHEDULED'
FROM movies m
JOIN screens s ON s.id BETWEEN 9 AND 12
WHERE m.id BETWEEN 1 AND 16;
