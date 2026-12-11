-- ============================================================================
-- Smart Hotel Reservation & Room Allocation System
-- Course: CSE222 - Object Oriented Programming Laboratory (DIU)
-- Database Schema & Initial Seed Data (MySQL 8.x / 8.4)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS smart_hotel_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE smart_hotel_db;

-- Drop in reverse foreign-key order for clean re-import
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS reservations;
DROP TABLE IF EXISTS rooms;
DROP TABLE IF EXISTS room_types;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS hotels;

-- 1. Hotels table (stores hotel and embedded Address fields per UML)
CREATE TABLE hotels (
    hotel_id VARCHAR(20) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    street VARCHAR(150) NOT NULL,
    city VARCHAR(80) NOT NULL,
    zip VARCHAR(20) NOT NULL,
    country VARCHAR(80) NOT NULL
);

-- 2. Users table (Customers & Admins - Single Table Inheritance for User hierarchy)
CREATE TABLE users (
    user_id VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    phone VARCHAR(30) NOT NULL,
    password VARCHAR(100) NOT NULL,
    role ENUM('CUSTOMER', 'ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 3. RoomTypes table (lookup table for room categories & base rates)
CREATE TABLE room_types (
    type_code VARCHAR(20) PRIMARY KEY,
    description VARCHAR(255) NOT NULL,
    base_price DECIMAL(10, 2) NOT NULL CHECK (base_price > 0),
    max_capacity INT NOT NULL CHECK (max_capacity > 0)
);

-- 4. Rooms table
CREATE TABLE rooms (
    room_id INT AUTO_INCREMENT PRIMARY KEY,
    hotel_id VARCHAR(20) NOT NULL,
    room_number VARCHAR(15) NOT NULL UNIQUE,
    type_code VARCHAR(20) NOT NULL,
    floor INT NOT NULL CHECK (floor >= 1),
    status ENUM('AVAILABLE', 'OCCUPIED', 'MAINTENANCE') NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT fk_rooms_hotel FOREIGN KEY (hotel_id) REFERENCES hotels(hotel_id) ON DELETE CASCADE,
    CONSTRAINT fk_rooms_type FOREIGN KEY (type_code) REFERENCES room_types(type_code) ON UPDATE CASCADE
);

-- 5. Reservations table (Bookings)
CREATE TABLE reservations (
    booking_id VARCHAR(25) PRIMARY KEY,
    user_id VARCHAR(20) NOT NULL,
    room_id INT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL CHECK (total_amount >= 0),
    pricing_strategy VARCHAR(60) NOT NULL,
    pricing_breakdown VARCHAR(400),
    status ENUM('CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT', 'CANCELLED') NOT NULL DEFAULT 'CONFIRMED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_dates CHECK (end_date > start_date),
    CONSTRAINT fk_res_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_res_room FOREIGN KEY (room_id) REFERENCES rooms(room_id)
);

-- Indexes to accelerate date-overlap availability searches
CREATE INDEX idx_res_room_dates ON reservations (room_id, start_date, end_date, status);
CREATE INDEX idx_res_user ON reservations (user_id);

-- 6. Payments table
CREATE TABLE payments (
    payment_id VARCHAR(25) PRIMARY KEY,
    booking_id VARCHAR(25) NOT NULL UNIQUE,
    amount DECIMAL(10, 2) NOT NULL CHECK (amount >= 0),
    refund_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00 CHECK (refund_amount >= 0),
    status ENUM('PAID', 'PENDING', 'REFUNDED', 'PARTIALLY_REFUNDED') NOT NULL DEFAULT 'PAID',
    payment_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pay_booking FOREIGN KEY (booking_id) REFERENCES reservations(booking_id) ON DELETE CASCADE
);

-- ============================================================================
-- Seed Data
-- ============================================================================

INSERT INTO hotels (hotel_id, name, street, city, zip, country) VALUES
('HTL-001', 'DIU Smart Grand Hotel', 'Birulia, Ashulia Road', 'Dhaka', '1216', 'Bangladesh');

INSERT INTO room_types (type_code, description, base_price, max_capacity) VALUES
('STANDARD', 'Comfortable standard room with AC, Wi-Fi, and city view', 3500.00, 2),
('DELUXE',   'Spacious deluxe room with king bed, balcony, and breakfast', 5500.00, 2),
('FAMILY',   'Two-bed family room ideal for groups and families', 7500.00, 4),
('SUITE',    'Luxury executive suite with living lounge and panoramic view', 11000.00, 3);

-- 12 rooms across 3 floors
INSERT INTO rooms (hotel_id, room_number, type_code, floor, status) VALUES
('HTL-001', '101', 'STANDARD', 1, 'AVAILABLE'),
('HTL-001', '102', 'STANDARD', 1, 'AVAILABLE'),
('HTL-001', '103', 'STANDARD', 1, 'AVAILABLE'),
('HTL-001', '104', 'STANDARD', 1, 'MAINTENANCE'),
('HTL-001', '201', 'DELUXE',   2, 'AVAILABLE'),
('HTL-001', '202', 'DELUXE',   2, 'AVAILABLE'),
('HTL-001', '203', 'DELUXE',   2, 'AVAILABLE'),
('HTL-001', '204', 'FAMILY',   2, 'AVAILABLE'),
('HTL-001', '301', 'FAMILY',   3, 'AVAILABLE'),
('HTL-001', '302', 'SUITE',    3, 'AVAILABLE'),
('HTL-001', '303', 'SUITE',    3, 'AVAILABLE'),
('HTL-001', '304', 'SUITE',    3, 'AVAILABLE');

-- Demo Accounts (Admin & Customers)
INSERT INTO users (user_id, name, email, phone, password, role) VALUES
('ADM-001', 'Syed Admin (Receptionist)', 'admin@smarthotel.com', '01700000001', 'admin123', 'ADMIN'),
('USR-001', 'Mahmudul Hasan Palash',     'palash@diu.edu.bd',    '01711111111', '1234',     'CUSTOMER'),
('USR-002', 'Nahmida Akter Maria',       'maria@diu.edu.bd',     '01722222222', '1234',     'CUSTOMER');

-- Sample Bookings (relative to current date so the UI shows live records immediately)
INSERT INTO reservations (booking_id, user_id, room_id, start_date, end_date, total_amount, pricing_strategy, pricing_breakdown, status) VALUES
('BKG-10001', 'USR-001', 1, DATE_ADD(CURDATE(), INTERVAL 5 DAY), DATE_ADD(CURDATE(), INTERVAL 7 DAY), 8750.00,
 'Dynamic (Seasonal + Occupancy)', 'Base 3500.00 x 2 nights x 1.25 (Peak Season) x 1.00 (Normal Occupancy)', 'CONFIRMED'),
('BKG-10002', 'USR-002', 5, DATE_ADD(CURDATE(), INTERVAL 10 DAY), DATE_ADD(CURDATE(), INTERVAL 13 DAY), 20625.00,
 'Dynamic (Seasonal + Occupancy)', 'Base 5500.00 x 3 nights x 1.25 (Peak Season) x 1.00 (Normal Occupancy)', 'CONFIRMED');

INSERT INTO payments (payment_id, booking_id, amount, refund_amount, status, payment_time) VALUES
('PAY-10001', 'BKG-10001', 8750.00,  0.00, 'PAID', NOW()),
('PAY-10002', 'BKG-10002', 20625.00, 0.00, 'PAID', NOW());
