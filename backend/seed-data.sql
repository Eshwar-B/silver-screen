-- ============================================================
-- BookMyShow Demo Seed Data — Hyderabad, Telangana, India
-- ============================================================
-- Run this command from the project root:
--   docker exec -i bookmyshow-mysql mysql -uroot -peshwar bookmyshow < backend/seed-data.sql
-- ============================================================

-- ── MOVIES (10) ──────────────────────────────────────────────────────────────
INSERT IGNORE INTO movies (id, title, description, duration_minutes, language, genre, release_date, active) VALUES
(1,  'Pushpa 2: The Rule',           'The fierce battle between Pushpa and the police continues.',           200, 'Telugu', 'Action',  '2024-12-05', TRUE),
(2,  'Kalki 2898 AD',               'A saviour is born in a dystopian wasteland.',                         180, 'Telugu', 'Sci-Fi',  '2024-06-27', TRUE),
(3,  'Salaar: Part 1 – Ceasefire',  'A tribal leader wages war against a corrupt empire.',                 175, 'Telugu', 'Action',  '2023-12-22', TRUE),
(4,  'Devara',                      'A coastal saga of power, betrayal and redemption.',                   170, 'Telugu', 'Action',  '2024-09-27', TRUE),
(5,  'RRR',                         'Two freedom fighters unite against the British Raj.',                 182, 'Telugu', 'Drama',   '2022-03-24', TRUE),
(6,  'Baahubali 2: The Conclusion', 'Mahendra Baahubali claims his rightful throne.',                      171, 'Telugu', 'Action',  '2017-04-28', TRUE),
(7,  'Animal',                      'A man returns from abroad, driven by vengeance.',                     201, 'Hindi',  'Action',  '2023-12-01', TRUE),
(8,  'Jawan',                       'A vigilante takes on a corrupt system.',                              169, 'Hindi',  'Action',  '2023-09-07', TRUE),
(9,  'Deadpool & Wolverine',        'The merc with a mouth teams up with Wolverine across timelines.',      128, 'English','Action',  '2024-07-26', TRUE),
(10, 'Dune: Part Two',              'Paul Atreides unites with the Fremen to defeat House Harkonnen.',      166, 'English','Sci-Fi',  '2024-03-01', TRUE);

-- ── THEATRES (5) ─────────────────────────────────────────────────────────────
INSERT IGNORE INTO theatres (id, name, city, address, active) VALUES
(1, 'PVR: Forum Mall',          'Hyderabad', 'Forum Mall, Kukatpally, Hyderabad - 500072',                 TRUE),
(2, 'INOX: GVK One',            'Hyderabad', 'GVK One Mall, Banjara Hills, Hyderabad - 500034',            TRUE),
(3, 'Asian CineSquare',         'Hyderabad', 'Gachibowli – Miyapur Rd, Gachibowli, Hyderabad - 500032',    TRUE),
(4, 'AMB Cinemas',              'Hyderabad', 'Next to Shilparamam, Kondapur, Hyderabad - 500084',          TRUE),
(5, 'Cinepolis: Sujana Forum',  'Hyderabad', 'Sujana Forum Mall, Kukatpally, Hyderabad - 500072',          TRUE);

-- ── SCREENS (3 per theatre = 15) ─────────────────────────────────────────────
INSERT IGNORE INTO screens (id, theatre_id, name, total_rows, total_seats_per_row, active) VALUES
-- PVR Forum Mall
(1,  1, 'Screen 1 – IMAX',     12, 18, TRUE),
(2,  1, 'Screen 2 – 4DX',      10, 14, TRUE),
(3,  1, 'Screen 3 – Standard',  10, 14, TRUE),
-- INOX GVK One
(4,  2, 'Screen 1 – Gold',     10, 12, TRUE),
(5,  2, 'Screen 2 – Silver',    8, 12, TRUE),
(6,  2, 'Screen 3 – Platinum', 10, 14, TRUE),
-- Asian CineSquare
(7,  3, 'Auditorium 1',         10, 14, TRUE),
(8,  3, 'Auditorium 2',         10, 14, TRUE),
(9,  3, 'Auditorium 3',          8, 12, TRUE),
-- AMB Cinemas
(10, 4, 'Screen 1 – Luxury',    10, 14, TRUE),
(11, 4, 'Screen 2 – Premium',   10, 14, TRUE),
(12, 4, 'Screen 3 – Standard',   8, 12, TRUE),
-- Cinepolis Sujana Forum
(13, 5, 'Screen 1',             10, 14, TRUE),
(14, 5, 'Screen 2',             10, 14, TRUE),
(15, 5, 'Screen 3',              8, 12, TRUE);

-- ── SEATS (generated for every screen) ───────────────────────────────────────
-- Rows A-B → RECLINER, C-D → PREMIUM, rest → REGULAR
DROP PROCEDURE IF EXISTS sp_seed_seats;
DELIMITER $$
CREATE PROCEDURE sp_seed_seats()
BEGIN
    DECLARE scr INT; DECLARE max_r INT; DECLARE max_s INT;
    DECLARE done INT DEFAULT 0;
    DECLARE cur CURSOR FOR SELECT id, total_rows, total_seats_per_row FROM screens;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = 1;
    OPEN cur;
    lp: LOOP
        FETCH cur INTO scr, max_r, max_s; IF done THEN LEAVE lp; END IF;
        SET @rn = 0;
        WHILE @rn < max_r DO
            SET @sn = 1;
            WHILE @sn <= max_s DO
                SET @typ = CASE WHEN @rn < 2 THEN 'RECLINER' WHEN @rn < 5 THEN 'PREMIUM' ELSE 'REGULAR' END;
                INSERT IGNORE INTO seats (screen_id, seat_row, seat_number, seat_type, active)
                VALUES (scr, CHAR(65 + @rn), @sn, @typ, TRUE);
                SET @sn = @sn + 1;
            END WHILE;
            SET @rn = @rn + 1;
        END WHILE;
    END LOOP;
    CLOSE cur;
END$$
DELIMITER ;
CALL sp_seed_seats();
DROP PROCEDURE sp_seed_seats;

-- ── SHOWS (today & tomorrow — ~25 shows) ─────────────────────────────────────
-- Use tomorrow so shows are always in the future regardless of when you run this
SET @today = CURDATE() + 1;

INSERT IGNORE INTO shows (movie_id, screen_id, show_start_time, show_end_time, base_price, status) VALUES
(1,  1,  TIMESTAMP(@today, '09:30:00'), TIMESTAMP(@today, '13:00:00'), 350.00, 'SCHEDULED'),
(2,  1,  TIMESTAMP(@today, '13:30:00'), TIMESTAMP(@today, '16:30:00'), 350.00, 'SCHEDULED'),
(3,  1,  TIMESTAMP(@today, '17:00:00'), TIMESTAMP(@today, '20:00:00'), 350.00, 'SCHEDULED'),
(7,  2,  TIMESTAMP(@today, '10:00:00'), TIMESTAMP(@today, '13:30:00'), 250.00, 'SCHEDULED'),
(8,  2,  TIMESTAMP(@today, '14:00:00'), TIMESTAMP(@today, '17:00:00'), 250.00, 'SCHEDULED'),
(9,  3,  TIMESTAMP(@today, '10:30:00'), TIMESTAMP(@today, '12:30:00'), 200.00, 'SCHEDULED'),
(10, 3,  TIMESTAMP(@today, '13:00:00'), TIMESTAMP(@today, '16:00:00'), 200.00, 'SCHEDULED'),
(5,  4,  TIMESTAMP(@today, '09:00:00'), TIMESTAMP(@today, '12:00:00'), 400.00, 'SCHEDULED'),
(6,  4,  TIMESTAMP(@today, '12:30:00'), TIMESTAMP(@today, '15:30:00'), 400.00, 'SCHEDULED'),
(4,  5,  TIMESTAMP(@today, '11:00:00'), TIMESTAMP(@today, '14:00:00'), 180.00, 'SCHEDULED'),
(3,  5,  TIMESTAMP(@today, '14:30:00'), TIMESTAMP(@today, '17:30:00'), 180.00, 'SCHEDULED'),
(1,  7,  TIMESTAMP(@today, '09:00:00'), TIMESTAMP(@today, '12:30:00'), 220.00, 'SCHEDULED'),
(5,  7,  TIMESTAMP(@today, '13:00:00'), TIMESTAMP(@today, '16:00:00'), 220.00, 'SCHEDULED'),
(2,  10, TIMESTAMP(@today, '10:00:00'), TIMESTAMP(@today, '13:00:00'), 500.00, 'SCHEDULED'),
(10, 10, TIMESTAMP(@today, '13:30:00'), TIMESTAMP(@today, '16:30:00'), 500.00, 'SCHEDULED'),
(4,  13, TIMESTAMP(@today, '10:30:00'), TIMESTAMP(@today, '13:30:00'), 200.00, 'SCHEDULED'),
(7,  13, TIMESTAMP(@today, '14:00:00'), TIMESTAMP(@today, '17:30:00'), 200.00, 'SCHEDULED'),
(8,  15, TIMESTAMP(@today, '11:00:00'), TIMESTAMP(@today, '14:00:00'), 180.00, 'SCHEDULED'),
(6,  15, TIMESTAMP(@today, '14:30:00'), TIMESTAMP(@today, '17:30:00'), 180.00, 'SCHEDULED'),
(2,  3,  TIMESTAMP(@today+1, '09:30:00'), TIMESTAMP(@today+1, '12:30:00'), 200.00, 'SCHEDULED'),
(9,  6,  TIMESTAMP(@today+1, '10:00:00'), TIMESTAMP(@today+1, '12:00:00'), 300.00, 'SCHEDULED'),
(1,  9,  TIMESTAMP(@today+1, '11:00:00'), TIMESTAMP(@today+1, '14:30:00'), 150.00, 'SCHEDULED');

-- ── SHOW SEAT INVENTORY (one row per seat × per show) ────────────────────────
DROP PROCEDURE IF EXISTS sp_seed_inventory;
DELIMITER $$
CREATE PROCEDURE sp_seed_inventory()
BEGIN
    DECLARE sid BIGINT; DECLARE scr BIGINT; DECLARE done INT DEFAULT 0;
    DECLARE cur CURSOR FOR SELECT s.id, s.screen_id FROM shows s;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = 1;
    OPEN cur;
    lp: LOOP
        FETCH cur INTO sid, scr; IF done THEN LEAVE lp; END IF;
        INSERT IGNORE INTO show_seat_inventory (seat_id, show_id, status, version)
        SELECT st.id, sid, 'AVAILABLE', 0 FROM seats st WHERE st.screen_id = scr;
    END LOOP;
    CLOSE cur;
END$$
DELIMITER ;
CALL sp_seed_inventory();
DROP PROCEDURE sp_seed_inventory;

-- ============================================================
-- Verify
--   SELECT 'movies'  tbl, COUNT(*) FROM movies UNION
--   SELECT 'theatres',  COUNT(*) FROM theatres UNION
--   SELECT 'screens',   COUNT(*) FROM screens UNION
--   SELECT 'seats',     COUNT(*) FROM seats UNION
--   SELECT 'shows',     COUNT(*) FROM shows UNION
--   SELECT 'inventory', COUNT(*) FROM show_seat_inventory;
-- ============================================================
