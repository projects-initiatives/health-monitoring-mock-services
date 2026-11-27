package org.project.initiatives.health;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;
import org.project.initiatives.repository.CityRepository;

/** Real database ping, DOWN while the DB_DOWN fault is active. */
@ApplicationScoped
@Readiness
public class DatabaseHealthCheck implements HealthCheck {

    private final CityRepository cities;
    private final ChaosState chaos;

    DatabaseHealthCheck(CityRepository cities, ChaosState chaos) {
        this.cities = cities;
        this.chaos = chaos;
    }

    @Override
    @Transactional
    public HealthCheckResponse call() {
        var b = HealthCheckResponse.named("database");
        if (chaos.isActive(Fault.DB_DOWN)) {
            return b.down().withData("reason", "DB_DOWN fault active").build();
        }
        try {
            cities.count(); // real round trip to the database
            return b.up().build();
        } catch (Exception e) {
            return b.down().withData("error", String.valueOf(e.getMessage())).build();
        }
    }
}
