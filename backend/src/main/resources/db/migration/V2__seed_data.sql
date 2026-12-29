-- ============================================================
-- SEED DATA — BookMyShow Demo (Hyderabad, Telangana, India)
-- ============================================================
-- Run: docker exec -i bookmyshow-mysql mysql -uroot -peshwar bookmyshow < backend/src/main/resources/db/migration/V2__seed_data.sql
-- ============================================================

-- ── MOVIES ────────────────────────────────────────────────────────────────────
INSERT IGNORE INTO movies (id, title, description, duration_minutes, language, genre, release_date, active) VALUES
(1,  'Pushpa 2: The Rule',           'The fierce battle between Pushpa and the police continues.',           200, 'Telugu', 'Action',  '2024-12-05', TRUE),
(2,  'Kalki 2898 AD',               'In a post-apocalyptic world, a hidden hero rises.',                   180, 'Telugu', 'Sci-Fi',  '2024-06-27', TRUE),
(3,  'Salaar: Part 1 – Ceasefire',  'A tribal leader fights against a corrupt empire.',                    175, 'Telugu', 'Action',  '2024-12-22', TRUE),
(4,  'Devara',                      'A coastal saga of power, betrayal, and redemption.',                   170, 'Telugu', 'Action',  '2024-09-27', TRUE),
(5,  'RRR',                         'Two revolutionaries fight against British rule in 1920s India.',      182, 'Telugu', 'Drama',   '2022-03-24', TRUE),
(6,  'Baahubali 2: The Conclusion', 'Mahendra Baahubali learns his true identity and fights for justice.', 171, 'Telugu', 'Action',  '2017-04-28', TRUE),
(7,  'Animal',                      'A man returns from abroad seeking vengeance against his enemies.',     201, 'Hindi',  'Action',  '2023-12-01', TRUE),
(8,  'Jawan',                       'A man driven by a cause takes on a corrupt system.',                  169, 'Hindi',  'Action',  '2023-09-07', TRUE),
(9,  'Deadpool & Wolverine',        'The merc with a mouth teams up with Wolverine across timelines.',      128, 'English','Action',  '2024-07-26', TRUE),
(10, 'Dune: Part Two',              'Paul Atreides unites with the Fremen to fight House Harkonnen.',      166, 'English','Sci-Fi',  '2024-03-01', TRUE);

-- ── THEATRES ──────────────────────────────────────────────────────────────────
INSERT IGNORE INTO theatres (id, name, city, address, active) VALUES
(1, 'PVR: Forum Mall',            'Hyderabad', 'Forum Mall, Kukatpally, Hyderabad - 500072',    TRUE),
(2, 'INOX: GVK One',              'Hyderabad', 'GVK One Mall, Banjara Hills, Hyderabad - 500034', TRUE),
(3, 'Asian CineSquare',           'Hyderabad', 'Gachibowli - Miyapur Rd, Gachibowli, Hyderabad - 500032', TRUE),
(4, 'AMB Cinemas',                'Hyderabad', 'Next to Shilparamam, Kondapur, Hyderabad - 500084', TRUE),
(5, 'Cinepolis: Sujana Forum',    'Hyderabad', 'Sujana Forum Mall, Kukatpally, Hyderabad - 500072', TRUE);

-- ── SCREENS (3 per theatre = 15 screens) ──────────────────────────────────────
INSERT IGNORE INTO screens (id, theatre_id, name, total_rows, total_seats_per_row, active) VALUES
-- PVR Forum Mall (theatre 1)
(1,  1, 'Screen 1 – IMAX',     12, 18, TRUE),
(2,  1, 'Screen 2 – 4DX',      10, 14, TRUE),
(3,  1, 'Screen 3 – Standard',  10, 14, TRUE),
-- INOX GVK One (theatre 2)
(4,  2, 'Screen 1 – Gold',      10, 12, TRUE),
(5,  2, 'Screen 2 – Silver',     8, 12, TRUE),
(6,  2, 'Screen 3 – Platinum',  10, 14, TRUE),
-- Asian CineSquare (theatre 3)
(7,  3, 'Auditorium 1',         10, 14, TRUE),
(8,  3, 'Auditorium 2',         10, 14, TRUE),
(9,  3, 'Auditorium 3',          8, 12, TRUE),
-- AMB Cinemas (theatre 4)
(10, 4, 'Screen 1 – Luxury',    10, 14, TRUE),
(11, 4, 'Screen 2 – Premium',   10, 14, TRUE),
(12, 4, 'Screen 3 – Standard',   8, 12, TRUE),
-- Cinepolis Sujana Forum (theatre 5)
(13, 5, 'Screen 1',             10, 14, TRUE),
(14, 5, 'Screen 2',             10, 14, TRUE),
(15, 5, 'Screen 3',              8, 12, TRUE);

-- ── SEATS (generated per screen using a stored procedure) ─────────────────────
-- For each screen, create rows A-J with seats 1-N and rows with seat types
DROP PROCEDURE IF EXISTS generate_seats;
DELIMITER $$
CREATE PROCEDURE generate_seats()
BEGIN
    DECLARE scr INT;
    DECLARE max_rows INT;
    DECLARE max_seats INT;
    DECLARE finished INT DEFAULT 0;

    DECLARE cur CURSOR FOR SELECT id, total_rows, total_seats_per_row FROM screens;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET finished = 1;

    OPEN cur;
    read_loop: LOOP
        FETCH cur INTO scr, max_rows, max_seats;
        IF finished THEN LEAVE read_loop; END IF;

        -- row letter: A=65, B=66, …
        SET @row_num = 0;
        WHILE @row_num < max_rows DO
            SET @seat_num = 1;
            WHILE @seat_num <= max_seats DO
                SET @seat_type = CASE
                    WHEN @row_num < 2 THEN 'RECLINER'    -- rows A, B
                    WHEN @row_num < 5 THEN 'PREMIUM'     -- rows C, D, E
                    ELSE 'REGULAR'                       -- rows F+
                END;
                INSERT IGNORE INTO seats (screen_id, seat_row, seat_number, seat_type, active)
                VALUES (scr, CHAR(65 + @row_num), @seat_num, @seat_type, TRUE);
                SET @seat_num = @seat_num + 1;
            END WHILE;
            SET @row_num = @row_num + 1;
        END WHILE;
    END LOOP;
    CLOSE cur;
END$$
DELIMITER ;

CALL generate_seats();
DROP PROCEDURE IF EXISTS generate_seats;

-- ── SHOWS (today & next 3 days) ──────────────────────────────────────────────
-- Adjust times relative to "today" so they don't expire
SET @today = CURDATE();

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
-- Tomorrow shows (Screen 3, 6, 9)
(2, 3, TIMESTAMP(@today + 1, '09:30:00'), TIMESTAMP(@today + 1, '12:30:00'), 200.00, 'SCHEDULED'),
(9, 6, TIMESTAMP(@today + 1, '10:00:00'), TIMESTAMP(@today + 1, '12:00:00'), 300.00, 'SCHEDULED'),
(1, 9, TIMESTAMP(@today + 1, '11:00:00'), TIMESTAMP(@today + 1, '14:30:00'), 150.00, 'SCHEDULED');

-- ── SHOW SEAT INVENTORY (generate for all shows) ─────────────────────────────
-- For every show, create inventory rows for every seat on that show's screen
DROP PROCEDURE IF EXISTS generate_inventory;
DELIMITER $$
CREATE PROCEDURE generate_inventory()
BEGIN
    DECLARE shw BIGINT;
    DECLARE scr BIGINT;
    DECLARE finished INT DEFAULT 0;

    DECLARE cur CURSOR FOR SELECT s.id, s.screen_id FROM shows s;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET finished = 1;

    OPEN cur;
    read_loop: LOOP
        FETCH cur INTO shw, scr;
        IF finished THEN LEAVE read_loop; END IF;

        INSERT IGNORE INTO show_seat_inventory (seat_id, show_id, status, version)
        SELECT st.id, shw, 'AVAILABLE', 0
        FROM seats st
        WHERE st.screen_id = scr;
    END LOOP;
    CLOSE cur;
END$$
DELIMITER ;

CALL generate_inventory();
DROP PROCEDURE IF EXISTS generate_inventory;

-- ============================================================
-- Done! Verify with:
--   SELECT COUNT(*) AS movies       FROM movies;
--   SELECT COUNT(*) AS theatres     FROM theatres;
--   SELECT COUNT(*) AS screens      FROM screens;
--   SELECT COUNT(*) AS seats        FROM seats;
--   SELECT COUNT(*) AS shows        FROM shows;
--   SELECT COUNT(*) AS inventory    FROM show_seat_inventory;
-- ============================================================
