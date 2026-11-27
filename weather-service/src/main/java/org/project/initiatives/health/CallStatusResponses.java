package org.project.initiatives.health;

import org.eclipse.microprofile.health.HealthCheckResponse;
import org.project.initiatives.FlightConsumer.CallStatus;

/** Builds the health response for "last call to a dependency" style checks. */
final class CallStatusResponses {

    private CallStatusResponses() {
    }

    /** @param chaosReason non-null when a chaos fault forces the check DOWN */
    static HealthCheckResponse of(String name, CallStatus status, String chaosReason) {
        var b = HealthCheckResponse.named(name);
        if (chaosReason != null) {
            return b.down().withData("reason", chaosReason).build();
        }
        if (status == null) {
            return b.up().withData("detail", "no calls yet").build();
        }
        b.withData("lastCall", status.at().toString());
        return status.ok() ? b.up().build() : b.down().withData("detail", String.valueOf(status.message())).build();
    }
}
