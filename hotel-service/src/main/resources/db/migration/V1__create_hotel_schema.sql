CREATE TABLE hotels (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    city VARCHAR(100) NOT NULL,
    country VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    description TEXT,
    star_rating SMALLINT NOT NULL CHECK (star_rating BETWEEN 1 AND 5),
    contact_email VARCHAR(150),
    contact_phone VARCHAR(40),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_hotels_name_city_lower
    ON hotels (LOWER(name), LOWER(city));
CREATE INDEX idx_hotels_city_lower
    ON hotels (LOWER(city));
CREATE INDEX idx_hotels_active
    ON hotels (active);

CREATE TABLE room_types (
    id UUID PRIMARY KEY,
    hotel_id UUID NOT NULL REFERENCES hotels(id) ON DELETE RESTRICT,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    capacity INTEGER NOT NULL CHECK (capacity >= 1),
    base_price_per_night NUMERIC(10, 2) NOT NULL CHECK (base_price_per_night > 0),
    currency CHAR(3) NOT NULL CHECK (currency ~ '^[A-Z]{3}$'),
    amenities TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (id, hotel_id)
);

CREATE UNIQUE INDEX uq_room_types_hotel_name_lower
    ON room_types (hotel_id, LOWER(name));
CREATE INDEX idx_room_types_hotel_id
    ON room_types (hotel_id);

CREATE TABLE rooms (
    id UUID PRIMARY KEY,
    hotel_id UUID NOT NULL REFERENCES hotels(id) ON DELETE RESTRICT,
    room_type_id UUID NOT NULL,
    room_number VARCHAR(20) NOT NULL,
    floor INTEGER,
    status VARCHAR(20) NOT NULL
        CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'MAINTENANCE', 'OUT_OF_SERVICE')),
    current_reservation_id UUID,
    notes TEXT,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    FOREIGN KEY (room_type_id, hotel_id) REFERENCES room_types(id, hotel_id) ON DELETE RESTRICT,
    CHECK (
        (status = 'OCCUPIED' AND current_reservation_id IS NOT NULL)
        OR (status <> 'OCCUPIED' AND current_reservation_id IS NULL)
    )
);

CREATE UNIQUE INDEX uq_rooms_hotel_number_lower
    ON rooms (hotel_id, LOWER(room_number));
CREATE INDEX idx_rooms_hotel_id
    ON rooms (hotel_id);
CREATE INDEX idx_rooms_room_type_id
    ON rooms (room_type_id);
CREATE INDEX idx_rooms_status
    ON rooms (status);
CREATE INDEX idx_rooms_current_reservation_id
    ON rooms (current_reservation_id);

CREATE TABLE room_reservation_operations (
    id UUID PRIMARY KEY,
    room_id UUID NOT NULL REFERENCES rooms(id) ON DELETE RESTRICT,
    reservation_id UUID NOT NULL,
    operation_type VARCHAR(30) NOT NULL
        CHECK (operation_type IN ('CHECK_IN', 'CHECK_IN_COMPENSATED', 'CHECK_OUT')),
    idempotency_key VARCHAR(100) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (room_id, reservation_id, operation_type, idempotency_key)
);

CREATE UNIQUE INDEX uq_room_reservation_checkout
    ON room_reservation_operations (room_id, reservation_id)
    WHERE operation_type = 'CHECK_OUT';

CREATE INDEX idx_room_res_ops_room_reservation
    ON room_reservation_operations (room_id, reservation_id);
