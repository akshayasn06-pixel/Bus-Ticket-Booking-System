-- =============================================
-- Bus Ticket Booking System - Schema Update
-- Run this AFTER setup.sql
-- =============================================
USE bus_booking_system;

-- ----------------------------
-- Table: users (NEW)
-- ----------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id      INT PRIMARY KEY AUTO_INCREMENT,
    username     VARCHAR(100) NOT NULL,
    email        VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(64) NOT NULL,   -- SHA-256 hex
    role         VARCHAR(20)  DEFAULT 'USER',  -- USER | ADMIN
    created_at   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

-- ----------------------------
-- ALTER: seats table
-- Add seat-locking columns
-- ----------------------------
ALTER TABLE seats
    ADD COLUMN is_locked  BOOLEAN   DEFAULT FALSE,
    ADD COLUMN locked_by  INT       NULL,
    ADD COLUMN lock_time  TIMESTAMP NULL,
    ADD CONSTRAINT fk_seat_locked_by
        FOREIGN KEY (locked_by) REFERENCES users(user_id) ON DELETE SET NULL;

-- ----------------------------
-- ALTER: bookings table
-- Add user_id column
-- ----------------------------
ALTER TABLE bookings
    ADD COLUMN user_id INT NULL,
    ADD CONSTRAINT fk_booking_user
        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL;

-- ----------------------------
-- ALTER: routes table
-- Add travel_date column
-- ----------------------------
ALTER TABLE routes
    ADD COLUMN travel_date DATE NULL;

-- Populate travel_date with sample dates
UPDATE routes SET travel_date = CURDATE() + INTERVAL 1 DAY  WHERE route_id = 1;
UPDATE routes SET travel_date = CURDATE() + INTERVAL 2 DAY  WHERE route_id = 2;
UPDATE routes SET travel_date = CURDATE() + INTERVAL 3 DAY  WHERE route_id = 3;
UPDATE routes SET travel_date = CURDATE() + INTERVAL 1 DAY  WHERE route_id = 4;
UPDATE routes SET travel_date = CURDATE() + INTERVAL 4 DAY  WHERE route_id = 5;

-- ----------------------------
-- Admin user (password: admin123)
-- SHA-256 of "admin123"
-- ----------------------------
INSERT IGNORE INTO users (username, email, password_hash, role) VALUES
('Admin', 'admin@busbooking.com', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a', 'ADMIN');

-- ----------------------------
-- Analytics VIEW: route_demand
-- ----------------------------
CREATE OR REPLACE VIEW vw_route_demand AS
SELECT
    r.route_id,
    r.source,
    r.destination,
    r.bus_name,
    r.fare,
    COUNT(b.booking_id)                           AS total_bookings,
    SUM(CASE WHEN b.status = 'CONFIRMED' THEN 1 ELSE 0 END) AS confirmed_bookings,
    SUM(CASE WHEN b.status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled_bookings
FROM routes r
LEFT JOIN bookings b ON r.route_id = b.route_id
GROUP BY r.route_id, r.source, r.destination, r.bus_name, r.fare
ORDER BY confirmed_bookings DESC;

-- ----------------------------
-- Analytics VIEW: seat_occupancy
-- ----------------------------
CREATE OR REPLACE VIEW vw_seat_occupancy AS
SELECT
    r.route_id,
    r.source,
    r.destination,
    r.bus_name,
    COUNT(s.seat_id)                                     AS total_seats,
    SUM(CASE WHEN s.is_booked = TRUE THEN 1 ELSE 0 END) AS booked_seats,
    ROUND(
        SUM(CASE WHEN s.is_booked = TRUE THEN 1 ELSE 0 END) * 100.0 / COUNT(s.seat_id), 2
    ) AS occupancy_pct
FROM routes r
JOIN seats s ON r.route_id = s.route_id
GROUP BY r.route_id, r.source, r.destination, r.bus_name;

-- ----------------------------
-- Analytics VIEW: peak_days
-- ----------------------------
CREATE OR REPLACE VIEW vw_peak_days AS
SELECT
    DATE(booking_date) AS booking_day,
    COUNT(*)           AS total_bookings
FROM bookings
WHERE status = 'CONFIRMED'
GROUP BY DATE(booking_date)
ORDER BY booking_day DESC;

-- Verify
SELECT 'Users table created' AS info, COUNT(*) AS count FROM users;
SELECT 'Schema update complete' AS info;
