package org.project.initiatives.chaos;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import org.project.initiatives.chaos.model.Fault;

import java.time.Duration;
import java.util.List;

/**
 * Chaos configuration, see application.properties.
 * Schedule times are plain seconds (e.g. chaos.schedule.period-seconds=360); latency is in milliseconds.
 */
@ConfigMapping(prefix = "chaos")
public interface ChaosConfig {

    /** Master switch. When false the /chaos API returns 404 and nothing is injected. */
    @WithDefault("true")
    boolean enabled();

    @WithDefault("1500")
    int latencyMs();

    @WithDefault("0.5")
    double errorRate();

    @WithDefault("300")
    int memoryMb();

    Schedule schedule();

    interface Schedule {
        /** Automatically trigger faults without any HTTP call. */
        @WithDefault("true")
        boolean enabled();

        /** Seconds after startup until the first fault. */
        @WithDefault("120")
        long initialDelaySeconds();

        /** Seconds between the starts of two consecutive faults. Must be longer than duration-ms. */
        @WithDefault("360")
        long periodSeconds();

        /** How long every scheduled fault lasts, in seconds. */
        @WithDefault("60")
        long durationSeconds();

        /** Faults to rotate through, one per cycle. */
        @WithDefault("READINESS_DOWN")
        List<Fault> faults();

        default Duration initialDelay() {
            return Duration.ofSeconds(initialDelaySeconds());
        }

        default Duration period() {
            return Duration.ofSeconds(periodSeconds());
        }

        default Duration duration() {
            return Duration.ofSeconds(durationSeconds());
        }
    }
}
