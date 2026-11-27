package org.project.initiatives.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.project.initiatives.FlightPoller;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;

/** Can we publish to Kafka? Based on the outcome of the last publish. */
@ApplicationScoped
@Readiness
public class KafkaProducerHealthCheck implements HealthCheck {

    private final FlightPoller poller;
    private final ChaosState chaos;

    KafkaProducerHealthCheck(FlightPoller poller, ChaosState chaos) {
        this.poller = poller;
        this.chaos = chaos;
    }

    @Override
    public HealthCheckResponse call() {
        var b = HealthCheckResponse.named("kafka-producer");
        if (chaos.isActive(Fault.KAFKA_DOWN)) {
            return b.down().withData("reason", "KAFKA_DOWN fault active").build();
        }
        var p = poller.lastPublish();
        if (p == null) {
            return b.up().build();
        }
        b.withData("lastPublish", p.at().toString());
        return p.ok() ? b.up().build() : b.down().withData("detail", String.valueOf(p.message())).build();
    }
}
