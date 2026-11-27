package org.project.initiatives.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import org.project.initiatives.entity.FlightRecord;

import java.util.List;

@ApplicationScoped
public class FlightRecordRepository implements PanacheRepository<FlightRecord> {

    /** Newest first, optionally only records whose nearest city has this name (case-insensitive). */
    public List<FlightRecord> latest(String city, int page, int size) {
        var query = city == null || city.isBlank()
                ? find("order by id desc")
                : find("lower(city.name) = ?1 order by id desc", city.toLowerCase());
        return query.page(page, size).list();
    }

    /** Record count and average temperature per nearest city. */
    public List<CityStats> stats() {
        return find("""
                select c.name, c.country, count(r), avg(r.temperatureC)
                from FlightRecord r join r.city c
                group by c.name, c.country order by count(r) desc
                """).project(CityStats.class).list();
    }
}
