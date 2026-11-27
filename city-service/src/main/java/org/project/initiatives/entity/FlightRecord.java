package org.project.initiatives.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** A flight position enriched with weather and the nearest city. */
@Entity
@Table(name = "flight_record")
public class FlightRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String icao24;
    public String callsign;
    @Column(name = "origin_country")
    public String originCountry;
    public double latitude;
    public double longitude;
    public Double altitude;
    public Double velocity;
    @Column(name = "observed_at")
    public LocalDateTime observedAt;
    @Column(name = "temperature_c")
    public Double temperatureC;
    @Column(name = "wind_speed_kmh")
    public Double windSpeedKmh;
    @Column(name = "weather_code")
    public Integer weatherCode;
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "city_id")
    public City city;
    @Column(name = "distance_km")
    public double distanceKm;
    @Column(name = "saved_at")
    public LocalDateTime savedAt;
}
