-- =============================================================================
-- HotelFlow Database Schema (PostgreSQL DDL)
-- Course: Advanced Object-Oriented Programming (OOP-2)
-- Technical University of Varna
-- Requirements Reference: FR-24, NFR-01, NFR-03, NFR-05
-- =============================================================================

-- 1. USERS TABLE (FR-01, FR-02, FR-03, FR-06, NFR-01)
CREATE TABLE IF NOT EXISTS users (
    user_id BIGSERIAL PRIMARY KEY,
    username VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150),
    email VARCHAR(150),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    role VARCHAR(50) NOT NULL,
    hotel_id BIGINT,
    created_by_user_id BIGINT
);

-- 2. HOTELS TABLE (FR-04, FR-05)
CREATE TABLE IF NOT EXISTS hotels (
    hotel_id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT REFERENCES users(user_id) ON DELETE SET NULL,
    manager_id BIGINT REFERENCES users(user_id) ON DELETE SET NULL,
    name VARCHAR(150) NOT NULL,
    address VARCHAR(255),
    phone VARCHAR(50),
    email VARCHAR(150)
);

-- 3. ROOM CATEGORIES TABLE (FR-08)
CREATE TABLE IF NOT EXISTS room_categories (
    category_id SERIAL PRIMARY KEY,
    hotel_id INT,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    base_price NUMERIC(10, 2) NOT NULL,
    capacity INT NOT NULL DEFAULT 2
);

-- 4. ROOMS TABLE (FR-08, FR-11)
CREATE TABLE IF NOT EXISTS rooms (
    room_id BIGSERIAL PRIMARY KEY,
    hotel_id BIGINT REFERENCES hotels(hotel_id) ON DELETE CASCADE,
    category_id INT REFERENCES room_categories(category_id) ON DELETE SET NULL,
    room_number VARCHAR(50) NOT NULL,
    floor INT DEFAULT 1,
    status VARCHAR(50) NOT NULL DEFAULT 'AVAILABLE'
);

-- 5. CLIENTS TABLE (FR-07, FR-12)
CREATE TABLE IF NOT EXISTS clients (
    client_id BIGSERIAL PRIMARY KEY,
    hotel_id BIGINT REFERENCES hotels(hotel_id) ON DELETE CASCADE,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150),
    phone VARCHAR(50),
    address VARCHAR(255),
    is_risky BOOLEAN NOT NULL DEFAULT FALSE,
    risk_reason VARCHAR(255)
);

-- 6. BOOKINGS TABLE (FR-09, FR-10, FR-11)
CREATE TABLE IF NOT EXISTS bookings (
    booking_id BIGSERIAL PRIMARY KEY,
    booking_number VARCHAR(50) UNIQUE NOT NULL,
    client_id BIGINT NOT NULL REFERENCES clients(client_id) ON DELETE CASCADE,
    room_id BIGINT NOT NULL REFERENCES rooms(room_id) ON DELETE CASCADE,
    receptionist_id BIGINT REFERENCES users(user_id) ON DELETE SET NULL,
    booking_type VARCHAR(50) DEFAULT 'STANDARD',
    cancellation_type VARCHAR(50) DEFAULT 'FREE',
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'CONFIRMED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_dates CHECK (end_date > start_date)
);

-- 7. CHECK-INS TABLE (FR-15, FR-18)
CREATE TABLE IF NOT EXISTS check_ins (
    check_in_id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(booking_id) ON DELETE CASCADE,
    actual_check_in_time TIMESTAMP,
    actual_check_out_time TIMESTAMP,
    status VARCHAR(50) NOT NULL DEFAULT 'CHECKED_IN',
    form_content VARCHAR(500)
);

-- 8. SEASONAL ADDITIONAL SERVICES TABLE (FR-13)
CREATE TABLE IF NOT EXISTS services (
    service_id BIGSERIAL PRIMARY KEY,
    hotel_id BIGINT REFERENCES hotels(hotel_id) ON DELETE CASCADE,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(255),
    price NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    season VARCHAR(50) NOT NULL DEFAULT 'ALL_YEAR',
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

-- 9. SERVICE USAGES TABLE (FR-13)
CREATE TABLE IF NOT EXISTS service_usages (
    usage_id BIGSERIAL PRIMARY KEY,
    service_id BIGINT NOT NULL REFERENCES services(service_id) ON DELETE CASCADE,
    client_id BIGINT NOT NULL REFERENCES clients(client_id) ON DELETE CASCADE,
    usage_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    quantity INT NOT NULL DEFAULT 1,
    total_price NUMERIC(10, 2) NOT NULL DEFAULT 0.00
);

-- 10. CLIENT RATINGS TABLE (FR-14)
CREATE TABLE IF NOT EXISTS client_ratings (
    rating_id BIGSERIAL PRIMARY KEY,
    client_id BIGINT NOT NULL REFERENCES clients(client_id) ON DELETE CASCADE,
    hotel_id BIGINT REFERENCES hotels(hotel_id) ON DELETE CASCADE,
    score INT NOT NULL CHECK (score BETWEEN 1 AND 5),
    comment VARCHAR(500),
    rating_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 11. ROOM RATINGS TABLE (FR-19)
CREATE TABLE IF NOT EXISTS room_ratings (
    rating_id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES rooms(room_id) ON DELETE CASCADE,
    score INT NOT NULL CHECK (score BETWEEN 1 AND 5),
    comment VARCHAR(500),
    rating_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 12. NOTIFICATIONS TABLE (FR-22)
CREATE TABLE IF NOT EXISTS notifications (
    notification_id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(user_id) ON DELETE CASCADE,
    message VARCHAR(500) NOT NULL,
    type VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN NOT NULL DEFAULT FALSE
);

-- Indexes for Fast Lookups
CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);
CREATE INDEX IF NOT EXISTS idx_rooms_status ON rooms(status);
CREATE INDEX IF NOT EXISTS idx_bookings_dates ON bookings(start_date, end_date);
CREATE INDEX IF NOT EXISTS idx_bookings_status ON bookings(status);
CREATE INDEX IF NOT EXISTS idx_services_season ON services(season);
