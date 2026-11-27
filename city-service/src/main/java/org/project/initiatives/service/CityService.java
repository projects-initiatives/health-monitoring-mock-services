package org.project.initiatives.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.project.initiatives.chaos.health.ChaosGuard;
import org.project.initiatives.entity.City;
import org.project.initiatives.entity.FlightRecord;
import org.project.initiatives.repository.CityRepository;
import org.project.initiatives.repository.CityStats;
import org.project.initiatives.repository.EnrichRequest;
import org.project.initiatives.repository.FlightRecordRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@ApplicationScoped
public class CityService {

    private final CityRepository cities;
    private final FlightRecordRepository records;
    private final ChaosGuard chaos;

    public record DbStatus(boolean ok, String message, Instant at) { }
    private final AtomicReference<DbStatus> lastDb = new AtomicReference<>();

    private final Counter saved, failed;
    private final Timer enrichTimer;

    CityService(CityRepository cities, FlightRecordRepository records, ChaosGuard chaos, MeterRegistry registry) {
        this.cities = cities;
        this.records = records;
        this.chaos = chaos;
        saved = registry.counter("city_records_saved_total");
        failed = registry.counter("city_records_failed_total");
        enrichTimer = registry.timer("city_enrich_duration");
        registry.gauge("city_records_count", this, CityService::safeCount);
    }

    public DbStatus lastDb() { return lastDb.get(); }

    private double safeCount() {
        try {
            return records.count();
        } catch (Exception e) {
            return -1;
        }
    }

    @Transactional
    public FlightRecord enrich(EnrichRequest req) {
        return enrichTimer.record(() -> {
            try {
                chaos.db();
                City nearest = nearestCity(req.flight().latitude(), req.flight().longitude());
                FlightRecord r = new FlightRecord();
                var f = req.flight();
                r.icao24 = f.icao24();
                r.callsign = f.callsign();
                r.originCountry = f.originCountry();
                r.latitude = f.latitude();
                r.longitude = f.longitude();
                r.altitude = f.altitude();
                r.velocity = f.velocity();
                r.observedAt = LocalDateTime.ofEpochSecond(f.timestamp(), 0, ZoneOffset.UTC);
                if (req.weather() != null) {
                    r.temperatureC = req.weather().temperatureC();
                    r.windSpeedKmh = req.weather().windSpeedKmh();
                    r.weatherCode = req.weather().weatherCode();
                }
                r.city = nearest;
                r.distanceKm = haversine(f.latitude(), f.longitude(), nearest.latitude, nearest.longitude);
                r.savedAt = LocalDateTime.now(ZoneOffset.UTC);
                records.persist(r);
                saved.increment();
                lastDb.set(new DbStatus(true, "ok", Instant.now()));
                return r;
            } catch (RuntimeException e) {
                failed.increment();
                lastDb.set(new DbStatus(false, e.getMessage(), Instant.now()));
                throw e;
            }
        });
    }

    City nearestCity(double lat, double lon) {
        City found = cities.nearest(lat, lon);
        if (found == null) {
            throw new IllegalStateException("No cities in database");
        }
        return found;
    }

    static double haversine(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * 6371 * Math.asin(Math.sqrt(a));
    }

    @Transactional
    public List<FlightRecord> list(String city, int page, int size) {
        chaos.db();
        return records.latest(city, page, size);
    }

    @Transactional
    public FlightRecord get(long id) {
        chaos.db();
        return records.findById(id);
    }

    @Transactional
    public List<CityStats> stats() {
        chaos.db();
        return records.stats();
    }
}
