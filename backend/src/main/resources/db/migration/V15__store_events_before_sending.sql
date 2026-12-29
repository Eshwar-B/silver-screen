-- V15: Events are saved with the booking or payment and sent to Kafka afterwards.
CREATE TABLE outbox_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    topic VARCHAR(100) NOT NULL,
    event_key VARCHAR(255) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Finds unpaid bookings to close and refunds to send, every minute.
CREATE INDEX idx_bookings_status_time ON bookings(booking_status, booked_at);
CREATE INDEX idx_payments_status ON payments(payment_status);
