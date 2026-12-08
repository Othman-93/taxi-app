USE fleet_db;
CREATE TABLE vehicles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    plate_number VARCHAR(6) NOT NULL,
    make VARCHAR(50) NOT NULL,
    model VARCHAR(50) NOT NULL,
    passenger_capacity INT NOT NULL,

    PRIMARY KEY (id),
    CONSTRAINT uq_vehicles_plate UNIQUE (plate_number),
    CONSTRAINT chk_vehicles_capacity CHECK (passenger_capacity > 0)
);

CREATE TABLE drivers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    license_number VARCHAR(50) NOT NULL,

    PRIMARY KEY (id),
    CONSTRAINT uq_drivers_license_number UNIQUE (license_number)
);

CREATE TABLE shifts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    driver_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    start_date DATETIME(6) NOT NULL,
    end_date DATETIME(6) DEFAULT NULL,
    status ENUM('AVAILABLE', 'ON_BREAK', 'RESERVED', 'BUSY') NOT NULL DEFAULT 'AVAILABLE',

    PRIMARY KEY (id),
    CONSTRAINT fk_shifts_driver FOREIGN KEY (driver_id) REFERENCES drivers (id),
    CONSTRAINT fk_shifts_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id)
);
