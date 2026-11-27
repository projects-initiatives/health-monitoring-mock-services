package org.project.initiatives.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import org.project.initiatives.entity.City;

import java.util.Map;

@ApplicationScoped
public class CityRepository implements PanacheRepository<City> {

    /** Nearest city by great-circle distance (haversine), ordered in the database. */
    public City nearest(double lat, double lon) {
        return find("""
                order by 2 * 6371 * asin(sqrt(
                  power(sin(radians(latitude - :lat) / 2), 2) +
                  cos(radians(:lat)) * cos(radians(latitude)) *
                  power(sin(radians(longitude - :lon) / 2), 2)))
                """, Map.of("lat", lat, "lon", lon)).firstResult();
    }
}
