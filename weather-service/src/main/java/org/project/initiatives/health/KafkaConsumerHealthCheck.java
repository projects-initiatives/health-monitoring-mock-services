package org.project.initiatives.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.project.initiatives.FlightConsumer;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;

/** Is the flight topic being consumed? DOWN while KAFKA_DOWN is active. */
@ApplicationScoped
@Readiness
public class KafkaConsumerHealthCheck implements HealthCheck {

    private final FlightConsumer consumer;
    private final ChaosState chaos;

    KafkaConsumerHealthCheck(FlightConsumer consumer, ChaosState chaos) {
        this.consumer = consumer;
        this.chaos = chaos;
    }

    @Override
    public HealthCheckResponse call() {
        return CallStatusResponses.of("kafka-consumer", consumer.lastConsume(),
                chaos.isActive(Fault.KAFKA_DOWN) ? "KAFKA_DOWN fault active" : null);
    }
}
