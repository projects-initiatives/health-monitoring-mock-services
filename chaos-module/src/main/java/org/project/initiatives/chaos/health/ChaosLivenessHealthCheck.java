package org.project.initiatives.chaos.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Liveness;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;

/** Driven purely by the LIVENESS_DOWN fault: the liveness probe goes DOWN while it is active. */
@ApplicationScoped
@Liveness
public class ChaosLivenessHealthCheck implements HealthCheck {

    private final ChaosState state;

    ChaosLivenessHealthCheck(ChaosState state) {
        this.state = state;
    }

    @Override
    public HealthCheckResponse call() {
        var b = HealthCheckResponse.named("chaos-liveness");
        return state.isActive(Fault.LIVENESS_DOWN)
                ? b.down().withData("reason", "LIVENESS_DOWN fault active").build()
                : b.up().build();
    }
}
