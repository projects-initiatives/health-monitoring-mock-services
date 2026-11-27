package org.project.initiatives.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Startup;

import java.util.Optional;

/** Startup check: the weather API and the city-service target are configured. */
@ApplicationScoped
@Startup
public class WeatherConfigHealthCheck implements HealthCheck {

    private final Optional<String> openMeteoUrl;
    private final Optional<String> cityServiceUrl;

    WeatherConfigHealthCheck(@ConfigProperty(name = "quarkus.rest-client.open-meteo.url") Optional<String> openMeteoUrl,
                             @ConfigProperty(name = "quarkus.rest-client.city-service.url") Optional<String> cityServiceUrl) {
        this.openMeteoUrl = openMeteoUrl;
        this.cityServiceUrl = cityServiceUrl;
    }

    @Override
    public HealthCheckResponse call() {
        var b = HealthCheckResponse.named("weather-config");
        if (openMeteoUrl.isEmpty()) {
            return b.down().withData("reason", "quarkus.rest-client.open-meteo.url is not set").build();
        }
        if (cityServiceUrl.isEmpty()) {
            return b.down().withData("reason", "quarkus.rest-client.city-service.url is not set").build();
        }
        return b.up().withData("cityService", cityServiceUrl.get()).build();
    }
}
