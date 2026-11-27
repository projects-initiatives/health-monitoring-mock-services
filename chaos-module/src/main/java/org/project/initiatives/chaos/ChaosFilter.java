package org.project.initiatives.chaos;

import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

/** Applies LATENCY and ERRORS to the business REST API. /chaos and /q/* are never affected. */
public class ChaosFilter {

    @Inject
    ChaosState state;

    @ServerRequestFilter
    public Uni<Response> apply(ContainerRequestContext ctx) {
        String path = ctx.getUriInfo().getPath();
        if (path.startsWith("/chaos") || path.startsWith("/q/")) {
            return Uni.createFrom().nullItem();
        }
        if (state.isActive(Fault.ERRORS) && ThreadLocalRandom.current().nextDouble() < state.errorRate()) {
            return Uni.createFrom().item(Response.serverError()
                    .entity("{\"error\":\"injected failure (chaos ERRORS)\"}")
                    .type("application/json").build());
        }
        if (state.isActive(Fault.LATENCY)) {
            return Uni.createFrom().<Response>nullItem()
                    .onItem().delayIt().by(Duration.ofMillis(state.latencyMs()));
        }
        return Uni.createFrom().nullItem();
    }
}
