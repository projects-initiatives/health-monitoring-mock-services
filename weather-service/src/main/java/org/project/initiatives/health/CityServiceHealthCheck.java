package org.project.initiatives.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.project.initiatives.FlightConsumer;

/** Could the last enriched flight be delivered to city-service? */
@ApplicationScoped
@Readiness
public class CityServiceHealthCheck implements HealthCheck {

    private final FlightConsumer consumer;

    CityServiceHealthCheck(FlightConsumer consumer) {
        this.consumer = consumer;
    }

    @Override
    public HealthCheckResponse call() {
        return CallStatusResponses.of("city-service", consumer.lastCity(), null);
    }
}
