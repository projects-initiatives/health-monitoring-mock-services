package org.project.initiatives.model;

/** Flight position sent over Kafka (topic "flights"). */
public record FlightEvent(String icao24, String callsign, String originCountry,
                          double latitude, double longitude,
                          Double altitude, Double velocity, long timestamp) {
}
