-- Database Name: cabapp

CREATE DATABASE IF NOT EXISTS cabapp;
USE cabapp;

-- Clean recreate of tables to handle refactored schemas
DROP TABLE IF EXISTS complaints;
DROP TABLE IF EXISTS bookings;
DROP TABLE IF EXISTS drivers;
DROP TABLE IF EXISTS users;


-- 1. Users Table (Common Attributes for all Roles)
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role ENUM('USER', 'DRIVER', 'ADMIN', 'SUPPORT') NOT NULL,
    phone VARCHAR(15),
    balance DOUBLE DEFAULT 500.00,
    created_at BIGINT NOT NULL
);

-- 2. Drivers Specialization Table (Driver-Exclusive Attributes)
CREATE TABLE IF NOT EXISTS drivers (
    user_id INT PRIMARY KEY,
    license_no VARCHAR(20) NOT NULL UNIQUE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT
);

-- 3. Bookings (Rides) Table
CREATE TABLE IF NOT EXISTS bookings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    driver_id INT DEFAULT NULL,
    source VARCHAR(100) NOT NULL,
    destination VARCHAR(100) NOT NULL,
    route VARCHAR(255) NOT NULL,
    distance DOUBLE NOT NULL,
    fare DOUBLE NOT NULL,
    ride_type ENUM('BIKE', 'AUTO', 'CAB') NOT NULL,
    passengers INT NOT NULL DEFAULT 1,
    status ENUM('PENDING', 'ACCEPTED', 'STARTED', 'REJECTED', 'COMPLETED', 'CANCELLED', 'SCHEDULED') DEFAULT 'PENDING',
    timestamp BIGINT NOT NULL,
    scheduled_time BIGINT DEFAULT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT,
    FOREIGN KEY (driver_id) REFERENCES users(id) ON DELETE RESTRICT
);

-- 4. Complaints Table
CREATE TABLE IF NOT EXISTS complaints (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    booking_id INT DEFAULT NULL,
    description TEXT NOT NULL,
    status ENUM('OPEN', 'CLOSED') DEFAULT 'OPEN',
    timestamp BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT,
    FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE RESTRICT
);

-- 5. Wallet Transactions Ledger Table
CREATE TABLE IF NOT EXISTS wallet_transactions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    amount DOUBLE NOT NULL,
    transaction_type ENUM('DEBIT', 'CREDIT', 'RECHARGE') NOT NULL,
    reference_id INT DEFAULT NULL,
    timestamp BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT
);
