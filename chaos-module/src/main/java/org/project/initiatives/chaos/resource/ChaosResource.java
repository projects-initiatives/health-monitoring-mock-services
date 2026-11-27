package org.project.initiatives.chaos.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.project.initiatives.chaos.ChaosConfig;
import org.project.initiatives.chaos.ChaosScheduler;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Admin API to inject failures by hand. Everything auto-expires after "duration". */
@Path("/chaos")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Chaos", description = "Inject failures into this service. Every fault expires on its own; /chaos and /q/* are never affected by LATENCY or ERRORS.")
public class ChaosResource {

    @Inject
    ChaosConfig config;
    @Inject
    ChaosState state;
    @Inject
    ChaosScheduler scheduler;

    @GET
    @Operation(summary = "Chaos status",
            description = "Available faults, currently active faults with remaining seconds, and the automatic schedule including the next fault.")
    @APIResponse(responseCode = "200", description = "Current chaos state")
    @APIResponse(responseCode = "404", description = "chaos.enabled=false")
    public Map<String, Object> status() {
        enabled();
        Map<String, Object> m = new LinkedHashMap<>();
        Map<String, Object> active = new LinkedHashMap<>();
        state.activeFaults().forEach((f, secs) ->
                active.put(f.name(), Map.of("remainingSeconds", secs, "source", state.originOf(f))));
        m.put("available", List.of(Fault.values()));
        m.put("active", active);
        m.put("schedule", scheduler.describe());
        return m;
    }

    /** POST /chaos/{fault}?duration=60s&value=1500 */
    @POST
    @Path("/{fault}")
    @Operation(summary = "Activate a fault",
            description = "Starts a fault that clears itself after the duration. Calling it again for an active fault restarts the timer.")
    @APIResponse(responseCode = "200", description = "Chaos state after activation")
    @APIResponse(responseCode = "400", description = "Unknown fault or invalid duration")
    @APIResponse(responseCode = "404", description = "chaos.enabled=false")
    public Map<String, Object> activate(
            @Parameter(description = "Fault name, case-insensitive", example = "DB_DOWN") @PathParam("fault") String fault,
            @Parameter(description = "How long the fault lasts: 30s, 5m, 1h or ISO-8601 (PT30S). Defaults to chaos.schedule.duration-seconds.", example = "60s")
            @QueryParam("duration") String duration,
            @Parameter(description = "Overrides the configured number for LATENCY (ms), ERRORS (0..1) and MEMORY (MB)", example = "3000")
            @QueryParam("value") Double value) {
        enabled();
        Fault f = parseFault(fault);
        Duration d = duration == null ? config.schedule().duration() : parseDuration(duration);
        state.activate(f, d, value, "manual");
        return status();
    }

    @DELETE
    @Path("/{fault}")
    @Operation(summary = "Clear one fault")
    @APIResponse(responseCode = "200", description = "Chaos state after clearing")
    @APIResponse(responseCode = "400", description = "Unknown fault")
    @APIResponse(responseCode = "404", description = "chaos.enabled=false")
    public Map<String, Object> clear(
            @Parameter(description = "Fault name, case-insensitive", example = "DB_DOWN") @PathParam("fault") String fault) {
        enabled();
        state.clear(parseFault(fault));
        return status();
    }

    @POST
    @Path("/reset")
    @Operation(summary = "Clear all faults")
    @APIResponse(responseCode = "200", description = "Chaos state after reset")
    @APIResponse(responseCode = "404", description = "chaos.enabled=false")
    public Map<String, Object> reset() {
        enabled();
        state.reset();
        return status();
    }

    private void enabled() {
        if (!config.enabled()) {
            throw new NotFoundException();
        }
    }

    private static Fault parseFault(String s) {
        try {
            return Fault.valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown fault '" + s + "', use one of " + List.of(Fault.values()));
        }
    }

    /** Accepts 30s, 5m, 1h or ISO-8601 (PT30S). */
    static Duration parseDuration(String s) {
        try {
            String t = s.trim().toLowerCase();
            if (t.matches("\\d+[smh]")) {
                long n = Long.parseLong(t.substring(0, t.length() - 1));
                return switch (t.charAt(t.length() - 1)) {
                    case 's' -> Duration.ofSeconds(n);
                    case 'm' -> Duration.ofMinutes(n);
                    default -> Duration.ofHours(n);
                };
            }
            return Duration.parse(s);
        } catch (RuntimeException e) {
            throw new BadRequestException("Invalid duration '" + s + "', use e.g. 30s, 5m, 1h");
        }
    }
}
