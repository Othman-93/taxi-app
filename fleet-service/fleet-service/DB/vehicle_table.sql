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