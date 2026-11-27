package org.project.initiatives.chaos.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Startup;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;

/** Driven purely by the STARTUP_DOWN fault: the startup probe goes DOWN while it is active. */
@ApplicationScoped
@Startup
public class ChaosStartupHealthCheck implements HealthCheck {

    private final ChaosState state;

    ChaosStartupHealthCheck(ChaosState state) {
        this.state = state;
    }

    @Override
    public HealthCheckResponse call() {
        var b = HealthCheckResponse.named("chaos-startup");
        return state.isActive(Fault.STARTUP_DOWN)
                ? b.down().withData("reason", "STARTUP_DOWN fault active").build()
                : b.up().build();
    }
}
