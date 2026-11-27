package org.project.initiatives.repository;

/** Payload sent by weather-service: flight + weather. */
public record EnrichRequest(Flight flight, Weather weather) {
    public record Flight(String icao24, String callsign, String originCountry,
                         double latitude, double longitude,
                         Double altitude, Double velocity, long timestamp) { }

    public record Weather(Double temperatureC, Double windSpeedKmh, Integer weatherCode) { }
}
