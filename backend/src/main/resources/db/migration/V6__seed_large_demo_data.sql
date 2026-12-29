-- ============================================================
-- V6: Seed 50 Movies and 50 Theatres with realistic demo data
-- ============================================================

-- ── ADD 34 NEW MOVIES (IDs 17 to 50) ─────────────────────────────────────────
INSERT IGNORE INTO movies (id, title, description, duration_minutes, language, genre, rating, release_date, poster_url, trailer_url, status, active) VALUES
(17, 'Inception', 'A thief who steals corporate secrets through the use of dream-sharing technology.', 148, 'English', 'Sci-Fi', 8.8, '2010-07-16', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/9gk7adHYeDvHkCSEqAvQNLV5Uge.jpg', 'https://www.youtube.com/watch?v=YoHD9XEInc0', 'NOW_SHOWING', TRUE),
(18, 'Avatar: The Way of Water', 'Jake Sully lives with his newfound family formed on the extrasolar moon Pandora.', 192, 'English', 'Action', 7.6, '2022-12-16', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/t6HIqrHeCPCWGDmEruCc1ihE81B.jpg', 'https://www.youtube.com/watch?v=d9MyW72ELq0', 'NOW_SHOWING', TRUE),
(19, 'Oppenheimer', 'The story of American scientist J. Robert Oppenheimer and his role in the development of the atomic bomb.', 180, 'English', 'Biography', 8.4, '2023-07-21', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/8Gxv8gSFCU0XGDykEGv7zR1n2ua.jpg', 'https://www.youtube.com/watch?v=uYPbbksJxIg', 'NOW_SHOWING', TRUE),
(20, 'Spider-Man: No Way Home', 'With Spider-Man''s identity now revealed, Peter asks Doctor Strange for help.', 148, 'English', 'Action', 8.2, '2021-12-17', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/1g0dhYtq4irTY1R80v9h3HStiE9.jpg', 'https://www.youtube.com/watch?v=JfVOs4VSpmA', 'NOW_SHOWING', TRUE),
(21, 'Avengers: Endgame', 'After the devastating events of Infinity War, the universe is in ruins.', 181, 'English', 'Action', 8.4, '2019-04-26', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/or06FN3Dka5tukK1e9sl16pB3iy.jpg', 'https://www.youtube.com/watch?v=TcMBFSGVi1c', 'NOW_SHOWING', TRUE),
(22, 'Gladiator II', 'Years after witnessing the death of Maximus at the hands of his uncle.', 148, 'English', 'Action', 7.5, '2024-11-22', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/2cxhvwyEwRlysAmRH4iodkvo0z5.jpg', 'https://www.youtube.com/watch?v=4rgYUipGJNo', 'NOW_SHOWING', TRUE),
(23, 'Pathaan', 'An Indian spy takes on the leader of a group of mercenaries.', 146, 'Hindi', 'Action', 6.0, '2023-01-25', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/m1b98sfQvD5t3Z1aCg90j9QjB3v.jpg', 'https://www.youtube.com/watch?v=vqu4z34wENw', 'NOW_SHOWING', TRUE),
(24, 'Gadar 2', 'Tara Singh returns to Pakistan to rescue his son.', 170, 'Hindi', 'Action', 5.5, '2023-08-11', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/5A6ZINMGG3lF2Jq2m5H8yJHT62r.jpg', 'https://www.youtube.com/watch?v=vhwdYQ-mF-o', 'NOW_SHOWING', TRUE),
(25, 'Fighter', 'Top IAF aviators come together in the face of imminent danger.', 166, 'Hindi', 'Action', 6.5, '2024-01-25', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/7bNXh5V4GZtI2l3WJ2uY7D6eP8f.jpg', 'https://www.youtube.com/watch?v=6amIq_mP4xM', 'NOW_SHOWING', TRUE),
(26, 'Shaitaan', 'A timeless tale of battle between good and evil with a family embodying the forces of righteousness.', 132, 'Hindi', 'Horror', 7.0, '2024-03-08', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/zF1R51K9P8M7h6D5Fm1E0O0OQ9v.jpg', 'https://www.youtube.com/watch?v=5bQZ9uE1iQ8', 'NOW_SHOWING', TRUE),
(27, 'Bhool Bhulaiyaa 3', 'Rooh Baba returns to face a formidable ghost.', 158, 'Hindi', 'Comedy-Horror', 6.8, '2024-11-01', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/7P2eR2qY1aZ5Q6A9E4t3N9V6bX.jpg', 'https://www.youtube.com/watch?v=P8a7mG4L9wU', 'NOW_SHOWING', TRUE),
(28, 'Singham Again', 'Bajirao Singham returns for another high-octane mission.', 165, 'Hindi', 'Action', 6.4, '2024-11-01', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/8M9O6Y8cT4sA5o8B6A8P5O9X5eY.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(29, 'Crew', 'Three working women find their destinies leading to some unwarranted situations.', 124, 'Hindi', 'Comedy', 6.2, '2024-03-29', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/A8aR0e1n7rW3x4t7Y8aR5j3k4r2.jpg', 'https://www.youtube.com/watch?v=6p1b2d4L5M0', 'NOW_SHOWING', TRUE),
(30, 'Hanu-Man', 'An ordinary boy unexpectedly gains superpowers.', 158, 'Telugu', 'Action-Fantasy', 8.0, '2024-01-12', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/kO8sBvC2Z3B6E8R2qA7J2C1H6U9.jpg', 'https://www.youtube.com/watch?v=u3A5P8D9V1g', 'NOW_SHOWING', TRUE),
(31, 'Guntur Kaaram', 'A highly inflammable story of a man from Guntur.', 159, 'Telugu', 'Action-Drama', 6.5, '2024-01-12', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/9V2ZqY8D5a8Y2Y7q5rT6X8e9F0Z.jpg', 'https://www.youtube.com/watch?v=8Vz9X7O5d5w', 'NOW_SHOWING', TRUE),
(32, 'Geetha Govindam', 'An innocent young lecturer is misunderstood as a pervert.', 148, 'Telugu', 'Rom-Com', 7.7, '2018-08-15', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/5L5E6f2r1K8X1q1X8w1J9Z5D8H7.jpg', 'https://www.youtube.com/watch?v=Vz8H5QyB8w8', 'NOW_SHOWING', TRUE),
(33, 'Ala Vaikunthapurramuloo', 'Bantu grows up being constantly subjected to his father''s scorn.', 165, 'Telugu', 'Action-Drama', 7.3, '2020-01-12', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/3r3P1r6H2Y5X2p6a3R4k3P2Z7T1.jpg', 'https://www.youtube.com/watch?v=teo-ewN-P8w', 'NOW_SHOWING', TRUE),
(34, 'Pushpa: The Rise', 'Story of Pushpa Raj, a lorry driver in Seshachalam forests.', 179, 'Telugu', 'Action', 7.6, '2021-12-17', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/rZ3A1r3K2B5X4k2P5q4Z8T1p6R7.jpg', 'https://www.youtube.com/watch?v=pKctjlxbMak', 'NOW_SHOWING', TRUE),
(35, 'Baahubali: The Beginning', 'In ancient India, an adventurous and daring man becomes involved in a decades-old feud.', 159, 'Telugu', 'Action-Fantasy', 8.0, '2015-07-10', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/1m9n4p1P4K1X1p2R8q6Z3T7k2R5.jpg', 'https://www.youtube.com/watch?v=sOEg_YZQsTI', 'NOW_SHOWING', TRUE),
(36, 'Arjun Reddy', 'A short-tempered house surgeon gets used to drugs and drinks.', 186, 'Telugu', 'Drama-Romance', 8.0, '2017-08-25', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/3k2P1r6H5Y4X5p1a2R3k1P1Z5T7.jpg', 'https://www.youtube.com/watch?v=aoE_1e_ZkX4', 'NOW_SHOWING', TRUE),
(37, 'Jersey', 'A failed cricketer decides to revive his cricketing career.', 157, 'Telugu', 'Drama-Sport', 8.5, '2019-04-19', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/1q6Z3P5R7T2k1R8p4P2q1T1Z5p4.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(38, 'Mahanati', 'Biography of Savitri, an actress from South India.', 177, 'Telugu', 'Biography', 8.5, '2018-05-09', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/7q2T1p5R6T1k4R3p2P1q5T1Z2p4.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(39, 'Eega', 'A murdered man is reincarnated as a housefly.', 145, 'Telugu', 'Action-Fantasy', 7.7, '2012-07-06', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/5p1Z2P7R1T2k1R8p4P2q3T1Z2p4.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(40, 'Magadheera', 'A bike stuntman recalls his previous life as a warrior.', 164, 'Telugu', 'Action-Fantasy', 7.7, '2009-07-31', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/2p3Z1P5R6T1k2R4p1P5q1T1Z4p2.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(41, 'Pokiri', 'A local goon is hired by a mafia boss.', 164, 'Telugu', 'Action', 8.0, '2006-04-28', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/1q2T3p4R5T1k6R7p8P9q1T1Z2p3.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(42, 'Athadu', 'A professional killer is hired to fake the assassination of a politician.', 172, 'Telugu', 'Action', 8.2, '2005-08-10', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/5p4Z1P2R3T1k4R5p6P7q8T1Z9p0.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(43, 'Srimanthudu', 'A multi-millionaire''s son adopts a village.', 163, 'Telugu', 'Drama', 7.5, '2015-08-07', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/2q1T5p6R4T1k3R2p1P8q9T1Z7p6.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(44, 'Bharat Ane Nenu', 'A young Oxford graduate becomes the Chief Minister of Andhra Pradesh.', 173, 'Telugu', 'Action-Drama', 7.5, '2018-04-20', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/9p8Z7P6R5T1k4R3p2P1q0T1Z9p8.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(45, 'Sarileru Neekevvaru', 'An army major is sent to Kurnool to keep a promise.', 169, 'Telugu', 'Action-Comedy', 6.0, '2020-01-11', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/3q4T5p6R7T1k8R9p0P1q2T1Z3p4.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(46, 'Maharshi', 'A rich businessman returns to India to mend his relationship with his friend.', 176, 'Telugu', 'Drama', 7.2, '2019-05-09', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/5p6Z7P8R9T1k0R1p2P3q4T1Z5p6.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(47, 'Janatha Garage', 'An environmentalist protects nature.', 162, 'Telugu', 'Action', 7.2, '2016-09-01', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/7q8T9p0R1T1k2R3p4P5q6T1Z7p8.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(48, 'Mirchi', 'A man returns to his country to reform his girlfriend''s warring family.', 155, 'Telugu', 'Action', 7.3, '2013-02-08', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/9p0Z1P2R3T1k4R5p6P7q8T1Z9p0.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(49, 'Chatrapathi', 'A displaced Sri Lankan Tamil finds himself in a new land.', 162, 'Telugu', 'Action', 7.6, '2005-09-29', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/1q2T3p4R5T1k6R7p8P9q0T1Z1p2.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE),
(50, 'Jalsa', 'A man who is deeply in love finds himself in a difficult situation.', 164, 'Telugu', 'Action-Comedy', 7.4, '2008-04-02', 'https://image.tmdb.org/t/p/w600_and_h900_bestv2/3p4Z5P6R7T1k8R9p0P1q2T1Z3p4.jpg', 'https://www.youtube.com/watch?v=yY1I7k4A_Uo', 'NOW_SHOWING', TRUE);

-- ── ADD 42 NEW THEATRES (IDs 9 to 50) ─────────────────────────────────────────
INSERT IGNORE INTO theatres (id, name, city, address, active) VALUES
(9, 'Sudarshan 35mm', 'Hyderabad', 'RTC X Road, Chikkadpally, Hyderabad - 500020', TRUE),
(10, 'Devi 70mm', 'Hyderabad', 'RTC X Road, Chikkadpally, Hyderabad - 500020', TRUE),
(11, 'PVR: Next Galleria', 'Hyderabad', 'Next Galleria Mall, Punjagutta, Hyderabad - 500082', TRUE),
(12, 'PVR: Icon Hitech City', 'Hyderabad', 'Inorbit Mall, Hitech City, Hyderabad - 500081', TRUE),
(13, 'PVR: Forum Sujana Mall', 'Hyderabad', 'Forum Sujana Mall, Kukatpally, Hyderabad - 500072', TRUE),
(14, 'PVR: RK Cineplex', 'Hyderabad', 'Banjara Hills, Hyderabad - 500034', TRUE),
(15, 'Inox: Maheshwari Parameshwari', 'Hyderabad', 'Kachiguda, Hyderabad - 500027', TRUE),
(16, 'Asian Radhika Multiplex', 'Hyderabad', 'ECIL Cross Road, Kapra, Hyderabad - 500062', TRUE),
(17, 'Asian Lakshmikala Cinema', 'Hyderabad', 'Moosapet, Hyderabad - 500018', TRUE),
(18, 'Asian GPR Multiplex', 'Hyderabad', 'Kukatpally, Hyderabad - 500072', TRUE),
(19, 'Asian Mubeen Cinema', 'Hyderabad', 'Bolarum, Secunderabad - 500010', TRUE),
(20, 'Sensation Cinema', 'Hyderabad', 'Khairatabad, Hyderabad - 500004', TRUE),
(21, 'Tivoli Cinema', 'Hyderabad', 'Secunderabad, Hyderabad - 500003', TRUE),
(22, 'Rama Krishna 35mm', 'Hyderabad', 'Abids, Hyderabad - 500001', TRUE),
(23, 'Rajyalakshmi Cinema', 'Hyderabad', 'Uppal, Hyderabad - 500039', TRUE),
(24, 'Gokul Theatre', 'Hyderabad', 'Erragadda, Hyderabad - 500018', TRUE),
(25, 'Vimal Theatre', 'Hyderabad', 'Balanagar, Hyderabad - 500037', TRUE),
(26, 'Shanthi Theatre', 'Hyderabad', 'Narayanaguda, Hyderabad - 500029', TRUE),
(27, 'Konark Theatre', 'Hyderabad', 'Dilsukhnagar, Hyderabad - 500060', TRUE),
(28, 'Mega Theatre', 'Hyderabad', 'Dilsukhnagar, Hyderabad - 500060', TRUE),
(29, 'Shiva Ganga Theatre', 'Hyderabad', 'Dilsukhnagar, Hyderabad - 500060', TRUE),
(30, 'Sri Sai Ram Theatre', 'Hyderabad', 'Malkajgiri, Secunderabad - 500047', TRUE),
(31, 'Sree Ramana 70mm', 'Hyderabad', 'Amberpet, Hyderabad - 500013', TRUE),
(32, 'Venkatadri Cinema', 'Hyderabad', 'Dilsukhnagar, Hyderabad - 500060', TRUE),
(33, 'Bramharamba Theatre', 'Hyderabad', 'Kukatpally, Hyderabad - 500072', TRUE),
(34, 'Arjun Theatre', 'Hyderabad', 'Kukatpally, Hyderabad - 500072', TRUE),
(35, 'Vishwanath Theatre', 'Hyderabad', 'Kukatpally, Hyderabad - 500072', TRUE),
(36, 'Sai Ranga Theatre', 'Hyderabad', 'Miyapur, Hyderabad - 500049', TRUE),
(37, 'SVC Sangeetha', 'Hyderabad', 'Secunderabad, Hyderabad - 500003', TRUE),
(38, 'Cinepolis: Mantra Mall', 'Hyderabad', 'Attapur, Hyderabad - 500048', TRUE),
(39, 'Cinepolis: CCPL Mall', 'Hyderabad', 'Malkajgiri, Secunderabad - 500047', TRUE),
(40, 'Inox: GSM Mall', 'Hyderabad', 'Miyapur, Hyderabad - 500049', TRUE),
(41, 'PVR: Central Mall', 'Hyderabad', 'Panjagutta, Hyderabad - 500082', TRUE),
(42, 'Asian Mukta A2 Cinemas', 'Hyderabad', 'Abids, Hyderabad - 500001', TRUE),
(43, 'Sri Prema Cinema', 'Hyderabad', 'Tarnaka, Hyderabad - 500007', TRUE),
(44, 'Sampoorna Cinema', 'Hyderabad', 'Vanastalipuram, Hyderabad - 500070', TRUE),
(45, 'Krishna Theatre', 'Hyderabad', 'Trimulgherry, Secunderabad - 500015', TRUE),
(46, 'Mahalaxmi Cinema', 'Hyderabad', 'Kothapet, Hyderabad - 500035', TRUE),
(47, 'Eeshwar Theatre', 'Hyderabad', 'Attapur, Hyderabad - 500048', TRUE),
(48, 'Sree Mayuri Theatre', 'Hyderabad', 'RTC X Road, Chikkadpally, Hyderabad - 500020', TRUE),
(49, 'Lakshmi Cinema', 'Hyderabad', 'L.B. Nagar, Hyderabad - 500074', TRUE),
(50, 'Santosh Theatre', 'Hyderabad', 'Abids, Hyderabad - 500001', TRUE);

-- ── ADD SCREENS FOR NEW THEATRES (1 screen per theatre to keep DB size manageable) ──
-- 42 theatres (IDs 9-50) will have 1 screen each (Screen IDs 25 to 66)
DROP PROCEDURE IF EXISTS generate_screens_v6;
DELIMITER $$
CREATE PROCEDURE generate_screens_v6()
BEGIN
    DECLARE t_id INT DEFAULT 9;
    DECLARE s_id INT DEFAULT 25;
    
    WHILE t_id <= 50 DO
        INSERT IGNORE INTO screens (id, theatre_id, name, total_rows, total_seats_per_row, active)
        VALUES (s_id, t_id, 'Screen 1', 8, 12, TRUE);
        SET t_id = t_id + 1;
        SET s_id = s_id + 1;
    END WHILE;
END$$
DELIMITER ;

CALL generate_screens_v6();
DROP PROCEDURE IF EXISTS generate_screens_v6;

-- ── GENERATE SEATS FOR NEW SCREENS ──────────────────────────────────────────
DROP PROCEDURE IF EXISTS generate_seats_v6;
DELIMITER $$
CREATE PROCEDURE generate_seats_v6()
BEGIN
    DECLARE scr INT;
    DECLARE max_rows INT;
    DECLARE max_seats INT;
    DECLARE finished INT DEFAULT 0;

    -- Only generate seats for the new screens (IDs >= 25)
    DECLARE cur CURSOR FOR SELECT id, total_rows, total_seats_per_row FROM screens WHERE id >= 25;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET finished = 1;

    OPEN cur;
    read_loop: LOOP
        FETCH cur INTO scr, max_rows, max_seats;
        IF finished THEN LEAVE read_loop; END IF;

        SET @row_num = 0;
        WHILE @row_num < max_rows DO
            SET @seat_num = 1;
            WHILE @seat_num <= max_seats DO
                SET @seat_type = CASE
                    WHEN @row_num < 2 THEN 'RECLINER'
                    WHEN @row_num < 5 THEN 'PREMIUM'
                    ELSE 'REGULAR'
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

CALL generate_seats_v6();
DROP PROCEDURE IF EXISTS generate_seats_v6;

-- ── SHOWS FOR NEW THEATRES & MOVIES ───────────────────────────────────────
SET @today = CURDATE();
SET @d1 = @today + INTERVAL 1 DAY;
SET @d2 = @today + INTERVAL 2 DAY;
SET @d3 = @today + INTERVAL 3 DAY;

DROP PROCEDURE IF EXISTS generate_shows_v6;
DELIMITER $$
CREATE PROCEDURE generate_shows_v6()
BEGIN
    DECLARE s_id INT DEFAULT 25;
    DECLARE m_id INT DEFAULT 17;
    DECLARE day_offset INT DEFAULT 1;
    DECLARE base_p DECIMAL(10,2) DEFAULT 150.00;
    
    WHILE s_id <= 66 DO
        -- Day 1
        INSERT IGNORE INTO shows (movie_id, screen_id, show_start_time, show_end_time, base_price, status)
        VALUES (m_id, s_id, CONCAT(CURDATE() + INTERVAL 1 DAY, ' 10:00:00'), CONCAT(CURDATE() + INTERVAL 1 DAY, ' 13:00:00'), base_p, 'SCHEDULED');
        INSERT IGNORE INTO shows (movie_id, screen_id, show_start_time, show_end_time, base_price, status)
        VALUES (m_id, s_id, CONCAT(CURDATE() + INTERVAL 1 DAY, ' 14:00:00'), CONCAT(CURDATE() + INTERVAL 1 DAY, ' 17:00:00'), base_p, 'SCHEDULED');
        
        -- Day 2
        INSERT IGNORE INTO shows (movie_id, screen_id, show_start_time, show_end_time, base_price, status)
        VALUES (m_id, s_id, CONCAT(CURDATE() + INTERVAL 2 DAY, ' 11:00:00'), CONCAT(CURDATE() + INTERVAL 2 DAY, ' 14:00:00'), base_p, 'SCHEDULED');
        INSERT IGNORE INTO shows (movie_id, screen_id, show_start_time, show_end_time, base_price, status)
        VALUES (m_id, s_id, CONCAT(CURDATE() + INTERVAL 2 DAY, ' 15:00:00'), CONCAT(CURDATE() + INTERVAL 2 DAY, ' 18:00:00'), base_p, 'SCHEDULED');

        -- Day 3
        INSERT IGNORE INTO shows (movie_id, screen_id, show_start_time, show_end_time, base_price, status)
        VALUES (m_id, s_id, CONCAT(CURDATE() + INTERVAL 3 DAY, ' 12:00:00'), CONCAT(CURDATE() + INTERVAL 3 DAY, ' 15:00:00'), base_p, 'SCHEDULED');
        
        SET s_id = s_id + 1;
        SET m_id = m_id + 1;
        -- Loop movies if m_id > 50
        IF m_id > 50 THEN
            SET m_id = 1;
        END IF;
    END WHILE;
END$$
DELIMITER ;

CALL generate_shows_v6();
DROP PROCEDURE IF EXISTS generate_shows_v6;

-- ── SHOW SEAT INVENTORY (generate only for newly created shows in V6) ────────
-- Shows created above will have IDs > (last show ID from V5). But an easy way is just to insert ignoring duplicates.
-- We can just run the inventory generation for ALL shows missing inventory.
INSERT IGNORE INTO show_seat_inventory (seat_id, show_id, status, version, updated_at)
SELECT st.id, s.id, 'AVAILABLE', 0, NOW()
FROM shows s
JOIN seats st ON st.screen_id = s.screen_id
WHERE NOT EXISTS (
    SELECT 1 FROM show_seat_inventory inv WHERE inv.show_id = s.id AND inv.seat_id = st.id
);
