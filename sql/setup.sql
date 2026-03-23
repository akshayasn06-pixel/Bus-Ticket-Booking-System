-- =============================================
-- Bus Ticket Booking System - Database Setup
-- =============================================

CREATE DATABASE IF NOT EXISTS bus_booking_system;
USE bus_booking_system;

-- ----------------------------
-- Table: routes
-- ----------------------------
DROP TABLE IF EXISTS bookings;
DROP TABLE IF EXISTS seats;
DROP TABLE IF EXISTS routes;

CREATE TABLE routes (
    route_id INT PRIMARY KEY AUTO_INCREMENT,
    source VARCHAR(100) NOT NULL,
    destination VARCHAR(100) NOT NULL,
    distance_km DECIMAL(6,2),
    fare DECIMAL(8,2) NOT NULL,
    bus_name VARCHAR(100) NOT NULL
);

-- ----------------------------
-- Table: seats
-- ----------------------------
CREATE TABLE seats (
    seat_id INT PRIMARY KEY AUTO_INCREMENT,
    route_id INT NOT NULL,
    seat_number INT NOT NULL,
    is_booked BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (route_id) REFERENCES routes(route_id) ON DELETE CASCADE,
    UNIQUE(route_id, seat_number)
);

-- ----------------------------
-- Table: bookings
-- ----------------------------
CREATE TABLE bookings (
    booking_id INT PRIMARY KEY AUTO_INCREMENT,
    route_id INT NOT NULL,
    seat_id INT NOT NULL,
    passenger_name VARCHAR(150) NOT NULL,
    booking_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) DEFAULT 'CONFIRMED',
    FOREIGN KEY (route_id) REFERENCES routes(route_id),
    FOREIGN KEY (seat_id) REFERENCES seats(seat_id)
);

-- ----------------------------
-- Insert Sample Routes
-- ----------------------------
INSERT INTO routes (source, destination, distance_km, fare, bus_name) VALUES
('Chennai', 'Bangalore', 350.00, 750.00, 'Express Deluxe A1'),
('Mumbai', 'Pune', 150.00, 400.00, 'Shivneri Gold'),
('Delhi', 'Jaipur', 280.00, 600.00, 'Royal Rajasthan'),
('Hyderabad', 'Vijayawada', 275.00, 550.00, 'AP Express'),
('Kolkata', 'Siliguri', 560.00, 900.00, 'North Bengal Express');

-- ----------------------------
-- Insert 40 seats per route
-- ----------------------------
DELIMITER //
CREATE PROCEDURE populate_seats()
BEGIN
    DECLARE r_id INT DEFAULT 1;
    DECLARE s_num INT DEFAULT 1;
    DECLARE max_route INT;
    
    SELECT MAX(route_id) INTO max_route FROM routes;
    
    WHILE r_id <= max_route DO
        SET s_num = 1;
        WHILE s_num <= 40 DO
            INSERT INTO seats (route_id, seat_number, is_booked) VALUES (r_id, s_num, FALSE);
            SET s_num = s_num + 1;
        END WHILE;
        SET r_id = r_id + 1;
    END WHILE;
END //
DELIMITER ;

CALL populate_seats();
DROP PROCEDURE IF EXISTS populate_seats;

-- Verify data
SELECT 'Routes inserted:' AS info, COUNT(*) AS count FROM routes;
SELECT 'Seats inserted:' AS info, COUNT(*) AS count FROM seats;
