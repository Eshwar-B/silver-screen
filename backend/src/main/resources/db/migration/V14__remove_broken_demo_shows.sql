-- V4 added demo shows about 1000 days ahead and gave three of them an impossible date.
-- Removes those that nobody booked. The other demo shows (V6, V7) stay.
DELETE i
FROM show_seat_inventory i
JOIN shows s ON s.id = i.show_id
WHERE (UNIX_TIMESTAMP(s.show_start_time) = 0 OR s.show_start_time > NOW() + INTERVAL 500 DAY)
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.show_id = s.id);

DELETE s
FROM shows s
WHERE (UNIX_TIMESTAMP(s.show_start_time) = 0 OR s.show_start_time > NOW() + INTERVAL 500 DAY)
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.show_id = s.id);
