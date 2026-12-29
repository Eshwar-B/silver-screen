-- V11: Give every show a row for each of its seats. Shows from V7, and shows created
-- through the admin API before this fix, had none and could not be booked.
INSERT INTO show_seat_inventory (seat_id, show_id, status, version)
SELECT s.id, sh.id, 'AVAILABLE', 0
FROM shows sh
JOIN seats s ON s.screen_id = sh.screen_id AND s.active = TRUE
LEFT JOIN show_seat_inventory inv ON inv.show_id = sh.id AND inv.seat_id = s.id
WHERE inv.id IS NULL;
