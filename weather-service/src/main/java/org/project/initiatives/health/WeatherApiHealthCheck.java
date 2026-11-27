package org.project.initiatives.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.project.initiatives.FlightConsumer;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;

/** Is Open-Meteo reachable? Based on the last call. */
@ApplicationScoped
@Readiness
public class WeatherApiHealthCheck implements HealthCheck {

    private final FlightConsumer consumer;
    private final ChaosState chaos;

    WeatherApiHealthCheck(FlightConsumer consumer, ChaosState chaos) {
        this.consumer = consumer;
        this.chaos = chaos;
    }

    @Override
    public HealthCheckResponse call() {
        return CallStatusResponses.of("weather-api", consumer.lastWeather(),
                chaos.isActive(Fault.EXTERNAL_API_DOWN) ? "EXTERNAL_API_DOWN fault active" : null);
    }
}
