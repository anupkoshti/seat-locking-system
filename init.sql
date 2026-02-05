-- Database initialization script

-- Users table for authentication
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL,
    phone VARCHAR(15),
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Roles table
CREATE TABLE roles (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) UNIQUE NOT NULL,
    description VARCHAR(255)
);

-- User roles junction table
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

-- Refresh tokens table
CREATE TABLE refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token VARCHAR(255) UNIQUE NOT NULL,
    expiry_date TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Insert default roles
INSERT INTO roles (name, description) VALUES
('ROLE_USER', 'Regular user role'),
('ROLE_ADMIN', 'Administrator role');

-- Sample users (password is 'password123' encoded with BCrypt)
INSERT INTO users (username, email, password, first_name, last_name, phone) VALUES
('john_doe', 'john@example.com', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2uheWG/igi.', 'John', 'Doe', '+1234567890'),
('jane_smith', 'jane@example.com', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2uheWG/igi.', 'Jane', 'Smith', '+1234567891'),
('admin_user', 'admin@example.com', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2uheWG/igi.', 'Admin', 'User', '+1234567892');

-- Assign roles to users
INSERT INTO user_roles (user_id, role_id) VALUES
(1, 1), -- john_doe -> ROLE_USER
(2, 1), -- jane_smith -> ROLE_USER
(3, 1), -- admin_user -> ROLE_USER
(3, 2); -- admin_user -> ROLE_ADMIN

-- Update existing bookings to reference actual users
UPDATE bookings SET user_id = 'john_doe' WHERE user_id = 'user123';
UPDATE seat_bookings SET user_id = 'john_doe' WHERE user_id = 'user123';

-- Movies table
CREATE TABLE movies (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    duration_minutes INTEGER NOT NULL,
    genre VARCHAR(100),
    rating VARCHAR(10),
    poster_url VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Theaters table
CREATE TABLE theaters (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    location VARCHAR(255) NOT NULL,
    total_seats INTEGER NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Shows table
CREATE TABLE shows (
    id BIGSERIAL PRIMARY KEY,
    movie_id BIGINT NOT NULL REFERENCES movies(id),
    theater_id BIGINT NOT NULL REFERENCES theaters(id),
    show_time TIMESTAMP NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Seats table
CREATE TABLE seats (
    id BIGSERIAL PRIMARY KEY,
    theater_id BIGINT NOT NULL REFERENCES theaters(id),
    row_number VARCHAR(5) NOT NULL,
    seat_number INTEGER NOT NULL,
    seat_type VARCHAR(20) DEFAULT 'REGULAR',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(theater_id, row_number, seat_number)
);

-- Seat bookings table (core locking mechanism)
CREATE TABLE seat_bookings (
    id BIGSERIAL PRIMARY KEY,
    show_id BIGINT NOT NULL REFERENCES shows(id),
    seat_id BIGINT NOT NULL REFERENCES seats(id),
    user_id VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE', -- AVAILABLE, LOCKED, BOOKED, EXPIRED
    lock_expiry TIMESTAMP,
    booking_time TIMESTAMP,
    payment_id VARCHAR(100),
    version INTEGER DEFAULT 0, -- For optimistic locking
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(show_id, seat_id)
);

-- Bookings table
CREATE TABLE bookings (
    id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(100) NOT NULL,
    show_id BIGINT NOT NULL REFERENCES shows(id),
    total_amount DECIMAL(10,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING, CONFIRMED, CANCELLED, EXPIRED
    payment_id VARCHAR(100),
    booking_reference VARCHAR(50) UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Booking seats junction table
CREATE TABLE booking_seats (
    booking_id BIGINT NOT NULL REFERENCES bookings(id),
    seat_booking_id BIGINT NOT NULL REFERENCES seat_bookings(id),
    PRIMARY KEY (booking_id, seat_booking_id)
);

-- Indexes for performance
CREATE INDEX idx_seat_bookings_show_status ON seat_bookings(show_id, status);
CREATE INDEX idx_seat_bookings_lock_expiry ON seat_bookings(lock_expiry) WHERE status = 'LOCKED';
CREATE INDEX idx_shows_movie_theater ON shows(movie_id, theater_id);
CREATE INDEX idx_bookings_user ON bookings(user_id);

-- Sample data
INSERT INTO movies (title, description, duration_minutes, genre, rating, poster_url) VALUES
('Avengers: Endgame', 'The epic conclusion to the Infinity Saga', 181, 'Action', 'PG-13', 'https://example.com/avengers.jpg'),
('The Dark Knight', 'Batman faces the Joker in Gotham City', 152, 'Action', 'PG-13', 'https://example.com/batman.jpg'),
('Inception', 'A thief enters dreams to plant ideas', 148, 'Sci-Fi', 'PG-13', 'https://example.com/inception.jpg');

INSERT INTO theaters (name, location, total_seats) VALUES
('PVR Cinemas Mall', 'Downtown Plaza', 100),
('INOX Theater', 'City Center', 150),
('Cineplex Grand', 'Westside Mall', 200);

-- Generate seats for theater 1 (10 rows, 10 seats each)
INSERT INTO seats (theater_id, row_number, seat_number, seat_type)
SELECT 1, chr(64 + row_num), seat_num, 
       CASE WHEN row_num <= 3 THEN 'PREMIUM' ELSE 'REGULAR' END
FROM generate_series(1, 10) row_num,
     generate_series(1, 10) seat_num;

-- Sample shows
INSERT INTO shows (movie_id, theater_id, show_time, price) VALUES
(1, 1, '2024-12-25 14:00:00', 250.00),
(1, 1, '2024-12-25 18:00:00', 300.00),
(2, 1, '2024-12-25 21:00:00', 280.00);

-- Initialize seat bookings for shows
INSERT INTO seat_bookings (show_id, seat_id, user_id, status)
SELECT s.id, st.id, 'system', 'AVAILABLE'
FROM shows s
CROSS JOIN seats st
WHERE s.theater_id = st.theater_id;