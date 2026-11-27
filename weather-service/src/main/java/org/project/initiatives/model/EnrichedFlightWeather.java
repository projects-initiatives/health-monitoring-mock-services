package org.project.initiatives.model;

/** Flight + weather at its position. Sent to city-service via REST. */
public record EnrichedFlightWeather(FlightEvent flight, Weather weather) {
    public record Weather(Double temperatureC, Double windSpeedKmh, Integer weatherCode) { }
}
