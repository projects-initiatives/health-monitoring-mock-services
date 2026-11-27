package org.project.initiatives.chaos.health;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.project.initiatives.chaos.exception.ChaosException;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;

/** Call these right before touching the DB, Kafka or an external API. */
@ApplicationScoped
public class ChaosGuard {

    @Inject
    ChaosState state;

    public void db() {
        check(Fault.DB_DOWN, "Database is unavailable (chaos DB_DOWN)");
    }

    public void kafka() {
        check(Fault.KAFKA_DOWN, "Kafka is unavailable (chaos KAFKA_DOWN)");
    }

    public void externalApi() {
        check(Fault.EXTERNAL_API_DOWN, "External API is unavailable (chaos EXTERNAL_API_DOWN)");
    }

    private void check(Fault fault, String message) {
        if (state.isActive(fault)) {
            throw new ChaosException(fault, message);
        }
    }
}
