CREATE TABLE city (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    country     VARCHAR(2)   NOT NULL,
    latitude    DOUBLE PRECISION NOT NULL,
    longitude   DOUBLE PRECISION NOT NULL
);

CREATE TABLE flight_record (
    id              BIGSERIAL PRIMARY KEY,
    icao24          VARCHAR(16) NOT NULL,
    callsign        VARCHAR(16),
    origin_country  VARCHAR(100),
    latitude        DOUBLE PRECISION NOT NULL,
    longitude       DOUBLE PRECISION NOT NULL,
    altitude        DOUBLE PRECISION,
    velocity        DOUBLE PRECISION,
    observed_at     TIMESTAMP NOT NULL,
    temperature_c   DOUBLE PRECISION,
    wind_speed_kmh  DOUBLE PRECISION,
    weather_code    INTEGER,
    city_id         BIGINT NOT NULL REFERENCES city(id),
    distance_km     DOUBLE PRECISION NOT NULL,
    saved_at        TIMESTAMP NOT NULL
);

CREATE INDEX idx_flight_record_city ON flight_record(city_id);
CREATE INDEX idx_flight_record_saved ON flight_record(saved_at DESC);
