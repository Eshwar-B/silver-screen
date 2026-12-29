-- ============================================================
-- V4: Refresh shows with future dates + regenerate inventory
-- ============================================================
-- This migration fixes the "no shows available" issue by
-- re-seeding all shows with dates 1000 days in the future.
-- ============================================================

-- Clean existing data (order matters due to FK constraints)
DELETE FROM show_seat_inventory;
DELETE FROM shows;

-- ── SHOWS (1000 days from today) ─────────────────────────────────────────────
SET @today = DATE_ADD(CURDATE(), INTERVAL 1000 DAY);

INSERT IGNORE INTO shows (movie_id, screen_id, show_start_time, show_end_time, base_price, status) VALUES
-- Screen 1: Pushpa 2, Kalki, Salaar
(1, 1, TIMESTAMP(@today, '09:30:00'), TIMESTAMP(@today, '13:00:00'), 350.00, 'SCHEDULED'),
(2, 1, TIMESTAMP(@today, '13:30:00'), TIMESTAMP(@today, '16:30:00'), 350.00, 'SCHEDULED'),
(3, 1, TIMESTAMP(@today, '17:00:00'), TIMESTAMP(@today, '20:00:00'), 350.00, 'SCHEDULED'),
-- Screen 2: Animal, Jawan
(7, 2, TIMESTAMP(@today, '10:00:00'), TIMESTAMP(@today, '13:30:00'), 250.00, 'SCHEDULED'),
(8, 2, TIMESTAMP(@today, '14:00:00'), TIMESTAMP(@today, '17:00:00'), 250.00, 'SCHEDULED'),
-- Screen 3: Deadpool & Wolverine, Dune 2
(9, 3, TIMESTAMP(@today, '10:30:00'), TIMESTAMP(@today, '12:30:00'), 200.00, 'SCHEDULED'),
(10,3, TIMESTAMP(@today, '13:00:00'), TIMESTAMP(@today, '16:00:00'), 200.00, 'SCHEDULED'),
-- Screen 4 (INOX Gold): RRR, Baahubali 2
(5, 4, TIMESTAMP(@today, '09:00:00'), TIMESTAMP(@today, '12:00:00'), 400.00, 'SCHEDULED'),
(6, 4, TIMESTAMP(@today, '12:30:00'), TIMESTAMP(@today, '15:30:00'), 400.00, 'SCHEDULED'),
-- Screen 5 (INOX Silver): Devara, Salaar
(4, 5, TIMESTAMP(@today, '11:00:00'), TIMESTAMP(@today, '14:00:00'), 180.00, 'SCHEDULED'),
(3, 5, TIMESTAMP(@today, '14:30:00'), TIMESTAMP(@today, '17:30:00'), 180.00, 'SCHEDULED'),
-- Screen 7 (Asian): Pushpa 2, RRR
(1, 7, TIMESTAMP(@today, '09:00:00'), TIMESTAMP(@today, '12:30:00'), 220.00, 'SCHEDULED'),
(5, 7, TIMESTAMP(@today, '13:00:00'), TIMESTAMP(@today, '16:00:00'), 220.00, 'SCHEDULED'),
-- Screen 10 (AMB Luxury): Kalki, Dune 2
(2, 10,TIMESTAMP(@today, '10:00:00'), TIMESTAMP(@today, '13:00:00'), 500.00, 'SCHEDULED'),
(10,10,TIMESTAMP(@today, '13:30:00'), TIMESTAMP(@today, '16:30:00'), 500.00, 'SCHEDULED'),
-- Screen 13 (Cinepolis): Devara, Animal
(4, 13,TIMESTAMP(@today, '10:30:00'), TIMESTAMP(@today, '13:30:00'), 200.00, 'SCHEDULED'),
(7, 13,TIMESTAMP(@today, '14:00:00'), TIMESTAMP(@today, '17:30:00'), 200.00, 'SCHEDULED'),
-- Screen 15 (Cinepolis small): Jawan, Baahubali 2
(8, 15,TIMESTAMP(@today, '11:00:00'), TIMESTAMP(@today, '14:00:00'), 180.00, 'SCHEDULED'),
(6, 15,TIMESTAMP(@today, '14:30:00'), TIMESTAMP(@today, '17:30:00'), 180.00, 'SCHEDULED'),
-- Next day shows
(2, 3, TIMESTAMP(@today + 1, '09:30:00'), TIMESTAMP(@today + 1, '12:30:00'), 200.00, 'SCHEDULED'),
(9, 6, TIMESTAMP(@today + 1, '10:00:00'), TIMESTAMP(@today + 1, '12:00:00'), 300.00, 'SCHEDULED'),
(1, 9, TIMESTAMP(@today + 1, '11:00:00'), TIMESTAMP(@today + 1, '14:30:00'), 150.00, 'SCHEDULED');

-- ── SHOW SEAT INVENTORY (regenerate for all shows) ───────────────────────────
INSERT INTO show_seat_inventory (seat_id, show_id, status, version)
SELECT st.id, s.id, 'AVAILABLE', 0
FROM shows s
JOIN seats st ON st.screen_id = s.screen_id;

-- ============================================================
-- Verify
--   SELECT COUNT(*) AS shows FROM shows;
--   SELECT COUNT(*) AS inventory FROM show_seat_inventory;
-- ============================================================
