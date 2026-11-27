package org.project.initiatives.repository;

import org.project.initiatives.entity.FlightRecord;

import java.time.LocalDateTime;

/** Public representation of a stored record. */
public record FlightRecordDto(Long id, String icao24, String callsign, String originCountry,
                              double latitude, double longitude, Double altitude, Double velocity,
                              LocalDateTime observedAt, Double temperatureC, Double windSpeedKmh,
                              Integer weatherCode, String nearestCity, String cityCountry,
                              double distanceKm, LocalDateTime savedAt) {

    public static FlightRecordDto of(FlightRecord r) {
        return new FlightRecordDto(r.id, r.icao24, r.callsign, r.originCountry, r.latitude, r.longitude,
                r.altitude, r.velocity, r.observedAt, r.temperatureC, r.windSpeedKmh, r.weatherCode,
                r.city.name, r.city.country, Math.round(r.distanceKm * 10) / 10.0, r.savedAt);
    }
}
