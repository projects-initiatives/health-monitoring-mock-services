package org.project.initiatives.chaos.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;

/** Driven purely by the READINESS_DOWN fault: the readiness probe goes DOWN while it is active. */
@ApplicationScoped
@Readiness
public class ChaosReadinessHealthCheck implements HealthCheck {

    private final ChaosState state;

    ChaosReadinessHealthCheck(ChaosState state) {
        this.state = state;
    }

    @Override
    public HealthCheckResponse call() {
        var b = HealthCheckResponse.named("chaos-readiness");
        return state.isActive(Fault.READINESS_DOWN)
                ? b.down().withData("reason", "READINESS_DOWN fault active").build()
                : b.up().build();
    }
}
