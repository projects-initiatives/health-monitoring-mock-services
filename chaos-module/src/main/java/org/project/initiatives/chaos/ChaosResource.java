package org.project.initiatives.chaos;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Admin API to inject failures by hand. Everything auto-expires after "duration". */
@Path("/chaos")
@Produces(MediaType.APPLICATION_JSON)
public class ChaosResource {

    @Inject
    ChaosConfig config;
    @Inject
    ChaosState state;
    @Inject
    ChaosScheduler scheduler;

    @GET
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
    public Map<String, Object> activate(@PathParam("fault") String fault,
                                        @QueryParam("duration") String duration,
                                        @QueryParam("value") Double value) {
        enabled();
        Fault f = parseFault(fault);
        Duration d = duration == null ? config.schedule().duration() : parseDuration(duration);
        state.activate(f, d, value, "manual");
        return status();
    }

    @DELETE
    @Path("/{fault}")
    public Map<String, Object> clear(@PathParam("fault") String fault) {
        enabled();
        state.clear(parseFault(fault));
        return status();
    }

    @POST
    @Path("/reset")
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
