package org.project.initiatives.repository;

/** Result row of {@link FlightRecordRepository#stats()}. */
public record CityStats(String city, String country, long records, Double avgTemperatureC) {
    public CityStats {
        if (avgTemperatureC != null) {
            avgTemperatureC = Math.round(avgTemperatureC * 10) / 10.0;
        }
    }
}
