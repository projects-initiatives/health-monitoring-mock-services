package org.project.initiatives.chaos.model;

import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;
import org.project.initiatives.chaos.ChaosConfig;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Holds the faults that are currently active. Every fault expires automatically. */
@ApplicationScoped
public class ChaosState {

    private static final Logger LOG = Logger.getLogger(ChaosState.class);

    private final ChaosConfig config;
    private final Map<Fault, Instant> expiry = new ConcurrentHashMap<>();
    private final Map<Fault, Double> overrides = new ConcurrentHashMap<>();
    private final Map<Fault, String> origin = new ConcurrentHashMap<>();
    private volatile List<byte[]> ballast = new ArrayList<>();

    ChaosState(ChaosConfig config, MeterRegistry registry) {
        this.config = config;
        registry.gauge("chaos.active.faults", expiry, m -> activeFaults().size());
    }

    public synchronized void activate(Fault fault, Duration duration, Double value, String source) {
        if (!config.enabled()) {
            return;
        }
        expiry.put(fault, Instant.now().plus(duration));
        origin.put(fault, source);
        if (value != null) {
            overrides.put(fault, value);
        } else {
            overrides.remove(fault);
        }
        if (fault == Fault.MEMORY) {
            allocate();
        }
        LOG.warnf("CHAOS fault %s ACTIVATED for %s (source=%s)", fault, duration, source);
    }

    public synchronized void clear(Fault fault) {
        if (expiry.remove(fault) != null) {
            overrides.remove(fault);
            origin.remove(fault);
            if (fault == Fault.MEMORY) {
                ballast = new ArrayList<>();
            }
            LOG.warnf("CHAOS fault %s CLEARED", fault);
        }
    }

    public synchronized void reset() {
        new ArrayList<>(expiry.keySet()).forEach(this::clear);
    }

    public boolean isActive(Fault fault) {
        if (!config.enabled()) {
            return false;
        }
        Instant until = expiry.get(fault);
        return until != null && Instant.now().isBefore(until);
    }

    public int latencyMs() {
        return overrides.getOrDefault(Fault.LATENCY, (double) config.latencyMs()).intValue();
    }

    public double errorRate() {
        return overrides.getOrDefault(Fault.ERRORS, config.errorRate());
    }

    /** Active faults with their remaining time in seconds. */
    public Map<Fault, Long> activeFaults() {
        Map<Fault, Long> result = new EnumMap<>(Fault.class);
        Instant now = Instant.now();
        expiry.forEach((f, until) -> {
            if (now.isBefore(until)) {
                result.put(f, Duration.between(now, until).toSeconds());
            }
        });
        return result;
    }

    public String originOf(Fault fault) {
        return origin.getOrDefault(fault, "unknown");
    }

    /** Releases expired faults. Runs every second. */
    @Scheduled(every = "1s", identity = "chaos-expiry")
    void sweep() {
        Instant now = Instant.now();
        expiry.forEach((f, until) -> {
            if (!now.isBefore(until)) {
                clear(f);
            }
        });
    }

    private void allocate() {
        int mb = Math.min(overrides.getOrDefault(Fault.MEMORY, (double) config.memoryMb()).intValue(), 1024);
        List<byte[]> chunks = new ArrayList<>(mb);
        for (int i = 0; i < mb; i++) {
            byte[] chunk = new byte[1024 * 1024];
            java.util.Arrays.fill(chunk, (byte) 1); // touch the pages so they really count as used
            chunks.add(chunk);
        }
        ballast = chunks;
    }
}
