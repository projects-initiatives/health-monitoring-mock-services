package org.project.initiatives.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Startup;

import java.util.List;
import java.util.Optional;

/** Startup check: the flight source and the search area are configured. */
@ApplicationScoped
@Startup
public class FlightConfigHealthCheck implements HealthCheck {

    private final boolean mockData;
    private final Optional<String> openSkyUrl;
    private final List<Double> bbox;

    FlightConfigHealthCheck(@ConfigProperty(name = "flight.mock-data", defaultValue = "false") boolean mockData,
                            @ConfigProperty(name = "quarkus.rest-client.opensky.url") Optional<String> openSkyUrl,
                            @ConfigProperty(name = "flight.bbox", defaultValue = "45.8,5.9,47.8,10.5") List<Double> bbox) {
        this.mockData = mockData;
        this.openSkyUrl = openSkyUrl;
        this.bbox = bbox;
    }

    @Override
    public HealthCheckResponse call() {
        var b = HealthCheckResponse.named("flight-config").withData("mockData", mockData);
        if (bbox.size() != 4) {
            return b.down().withData("reason", "flight.bbox needs 4 values, found " + bbox.size()).build();
        }
        if (!mockData && openSkyUrl.isEmpty()) {
            return b.down().withData("reason", "quarkus.rest-client.opensky.url is not set").build();
        }
        return b.up().build();
    }
}
