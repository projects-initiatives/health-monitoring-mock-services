package org.project.initiatives.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.project.initiatives.FlightPoller;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;

/** Is the flight data source reachable? Based on the outcome of the last poll. */
@ApplicationScoped
@Readiness
public class FlightApiHealthCheck implements HealthCheck {

    private final FlightPoller poller;
    private final ChaosState chaos;

    FlightApiHealthCheck(FlightPoller poller, ChaosState chaos) {
        this.poller = poller;
        this.chaos = chaos;
    }

    @Override
    public HealthCheckResponse call() {
        var b = HealthCheckResponse.named("flight-api");
        if (chaos.isActive(Fault.EXTERNAL_API_DOWN)) {
            return b.down().withData("reason", "EXTERNAL_API_DOWN fault active").build();
        }
        var p = poller.lastPoll();
        if (p == null) {
            return b.up().withData("lastPoll", "not yet polled").build();
        }
        b.withData("lastPoll", p.at().toString()).withData("detail", String.valueOf(p.message()));
        return p.ok() ? b.up().build() : b.down().build();
    }
}
