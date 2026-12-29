-- V10: Record which booking holds each seat, so that only that booking can pay for it or release it.
ALTER TABLE show_seat_inventory
    ADD COLUMN booking_id BIGINT NULL AFTER lock_expires_at,
    ADD CONSTRAINT fk_inventory_booking FOREIGN KEY (booking_id) REFERENCES bookings(id);

-- Existing seats: a booked seat belongs to its latest paid booking, a locked one to its latest unpaid booking.
UPDATE show_seat_inventory inv
JOIN (
    SELECT b.show_id, bs.seat_id, b.booking_status, MAX(b.id) AS booking_id
    FROM bookings b
    JOIN booking_seats bs ON bs.booking_id = b.id
    WHERE b.booking_status IN ('CONFIRMED', 'INITIATED')
    GROUP BY b.show_id, bs.seat_id, b.booking_status
) latest ON latest.show_id = inv.show_id
        AND latest.seat_id = inv.seat_id
        AND latest.booking_status = IF(inv.status = 'BOOKED', 'CONFIRMED', 'INITIATED')
SET inv.booking_id = latest.booking_id
WHERE inv.status IN ('BOOKED', 'LOCKED');
