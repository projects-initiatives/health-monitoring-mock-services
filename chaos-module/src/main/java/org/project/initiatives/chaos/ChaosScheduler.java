package org.project.initiatives.chaos;

import io.quarkus.runtime.StartupEvent;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;
import org.project.initiatives.chaos.model.ChaosState;
import org.project.initiatives.chaos.model.Fault;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fires faults on a fixed timeline defined in application.properties, no HTTP call needed:
 * fault #n starts at initial-delay-seconds + n * period-seconds and lasts for duration-seconds.
 */
@ApplicationScoped
public class ChaosScheduler {

    private static final Logger LOG = Logger.getLogger(ChaosScheduler.class);

    @Inject
    ChaosConfig config;
    @Inject
    ChaosState state;

    private volatile Instant startedAt;
    private volatile long lastCycle = -1;

    void onStart(@Observes StartupEvent ev) {
        startedAt = Instant.now();
        var s = config.schedule();
        if (config.enabled() && s.enabled()) {
            if (s.period().compareTo(s.duration()) <= 0) {
                LOG.warn("chaos.schedule.period-seconds should be longer than chaos.schedule.duration-seconds");
            }
            LOG.warnf("CHAOS schedule: first fault in %s, every %s, lasting %s, rotating %s",
                    s.initialDelay(), s.period(), s.duration(), s.faults());
        }
    }

    @Scheduled(every = "1s", identity = "chaos-scheduler")
    void tick() {
        var s = config.schedule();
        if (!config.enabled() || !s.enabled() || s.faults().isEmpty() || startedAt == null) {
            return;
        }
        Duration sinceFirst = Duration.between(startedAt, Instant.now()).minus(s.initialDelay());
        if (sinceFirst.isNegative()) {
            return;
        }
        long cycle = sinceFirst.toMillis() / s.period().toMillis();
        Duration inCycle = Duration.ofMillis(sinceFirst.toMillis() % s.period().toMillis());
        if (cycle != lastCycle && inCycle.compareTo(s.duration()) < 0) {
            lastCycle = cycle;
            Fault fault = s.faults().get((int) (cycle % s.faults().size()));
            state.activate(fault, s.duration().minus(inCycle), null, "schedule#" + cycle);
        }
    }

    /** Description of the timeline for GET /chaos. */
    public Map<String, Object> describe() {
        var s = config.schedule();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", config.enabled() && s.enabled());
        m.put("initialDelay", s.initialDelay().toString());
        m.put("period", s.period().toString());
        m.put("duration", s.duration().toString());
        m.put("faults", s.faults());
        if (startedAt != null && config.enabled() && s.enabled() && !s.faults().isEmpty()) {
            Duration sinceFirst = Duration.between(startedAt, Instant.now()).minus(s.initialDelay());
            long next = sinceFirst.isNegative() ? 0
                    : sinceFirst.toMillis() / s.period().toMillis() + (lastCycle >= sinceFirst.toMillis() / s.period().toMillis() ? 1 : 0);
            Instant at = startedAt.plus(s.initialDelay()).plus(s.period().multipliedBy(next));
            List<Fault> faults = s.faults();
            m.put("nextFault", faults.get((int) (next % faults.size())));
            m.put("nextFaultAt", at.toString());
            m.put("nextFaultInSeconds", Math.max(0, Duration.between(Instant.now(), at).toSeconds()));
        }
        return m;
    }
}
