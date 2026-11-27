package org.project.initiatives.health;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Startup;
import org.project.initiatives.repository.CityRepository;

/** Startup check: the seeded city table is needed to enrich anything. */
@ApplicationScoped
@Startup
public class CitiesLoadedHealthCheck implements HealthCheck {

    private final CityRepository cities;

    CitiesLoadedHealthCheck(CityRepository cities) {
        this.cities = cities;
    }

    @Override
    @Transactional
    public HealthCheckResponse call() {
        var b = HealthCheckResponse.named("cities-loaded");
        try {
            long n = cities.count();
            return (n > 0 ? b.up() : b.down()).withData("cities", n).build();
        } catch (Exception e) {
            return b.down().withData("error", String.valueOf(e.getMessage())).build();
        }
    }
}
