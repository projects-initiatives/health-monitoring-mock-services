package org.project.initiatives;

import org.project.initiatives.client.OpenSkyClient;
import org.project.initiatives.model.FlightEvent;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;
import org.project.initiatives.chaos.health.ChaosGuard;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

/** Polls OpenSky and publishes every flight to Kafka. */
@ApplicationScoped
public class FlightPoller {

    private static final Logger LOG = Logger.getLogger(FlightPoller.class);

    private final OpenSkyClient openSky;
    private final Emitter<String> emitter;
    private final JsonMapper mapper;
    private final ChaosGuard chaos;
    private final int maxPerPoll;
    private final boolean mockData;
    private final List<Double> bbox;

    private final Counter apiCalls, apiErrors, published, publishErrors;
    private final Random random = new Random();

    /** Result of the last poll, read by the health checks. */
    public record PollStatus(boolean ok, String message, Instant at) { }
    private final AtomicReference<PollStatus> lastPoll = new AtomicReference<>();
    private final AtomicReference<PollStatus> lastPublish = new AtomicReference<>();

    FlightPoller(@RestClient OpenSkyClient openSky,
                 @Channel("flights-out") Emitter<String> emitter,
                 JsonMapper mapper,
                 ChaosGuard chaos,
                 MeterRegistry registry,
                 @ConfigProperty(name = "flight.max-per-poll", defaultValue = "10") int maxPerPoll,
                 @ConfigProperty(name = "flight.mock-data", defaultValue = "false") boolean mockData,
                 @ConfigProperty(name = "flight.bbox", defaultValue = "45.8,5.9,47.8,10.5") List<Double> bbox) {
        this.openSky = openSky;
        this.emitter = emitter;
        this.mapper = mapper;
        this.chaos = chaos;
        this.maxPerPoll = maxPerPoll;
        this.mockData = mockData;
        this.bbox = bbox;
        apiCalls = registry.counter("flight_api_calls_total");
        apiErrors = registry.counter("flight_api_errors_total");
        published = registry.counter("flight_events_published_total");
        publishErrors = registry.counter("flight_publish_errors_total");
    }

    public PollStatus lastPoll() { return lastPoll.get(); }
    public PollStatus lastPublish() { return lastPublish.get(); }

    @Scheduled(every = "{flight.poll-interval:30s}", delayed = "5s", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void poll() {
        List<FlightEvent> flights;
        apiCalls.increment();
        try {
            chaos.externalApi();
            flights = mockData ? mock() : fetch();
            lastPoll.set(new PollStatus(true, flights.size() + " flights", Instant.now()));
        } catch (Exception e) {
            apiErrors.increment();
            lastPoll.set(new PollStatus(false, e.getMessage(), Instant.now()));
            LOG.warnf("Flight API call failed: %s", e.getMessage());
            return;
        }
        for (FlightEvent f : flights) {
            try {
                chaos.kafka();
                emitter.send(mapper.writeValueAsString(f));
                published.increment();
                lastPublish.set(new PollStatus(true, "published " + f.icao24(), Instant.now()));
            } catch (Exception e) {
                publishErrors.increment();
                lastPublish.set(new PollStatus(false, e.getMessage(), Instant.now()));
                LOG.warnf("Publishing to Kafka failed: %s", e.getMessage());
                return;
            }
        }
        LOG.infof("Published %d flights", flights.size());
    }

    private List<FlightEvent> fetch() {
        JsonNode root = openSky.states(bbox.get(0), bbox.get(1), bbox.get(2), bbox.get(3));
        List<FlightEvent> out = new ArrayList<>();
        JsonNode states = root.path("states");
        long ts = root.path("time").asLong(Instant.now().getEpochSecond());
        for (JsonNode s : states) {
            if (out.size() >= maxPerPoll) break;
            // [0]=icao24 [1]=callsign [2]=origin_country [5]=lon [6]=lat [7]=baro_altitude [9]=velocity
            if (s.get(5).isNull() || s.get(6).isNull()) continue;
            out.add(new FlightEvent(s.get(0).asString(), s.get(1).asString().trim(), s.get(2).asString(),
                    s.get(6).asDouble(), s.get(5).asDouble(),
                    s.get(7).isNull() ? null : s.get(7).asDouble(),
                    s.get(9).isNull() ? null : s.get(9).asDouble(), ts));
        }
        return out;
    }

    /** Synthetic flights over Europe, used when OpenSky is rate limited (flight.mock-data=true). */
    private List<FlightEvent> mock() {
        List<FlightEvent> out = new ArrayList<>();
        for (int i = 0; i < maxPerPoll; i++) {
            out.add(new FlightEvent(String.format("mock%02d", i), "MCK" + (100 + i), "Switzerland",
                    43 + random.nextDouble() * 10, 2 + random.nextDouble() * 20,
                    8000 + random.nextDouble() * 4000, 200 + random.nextDouble() * 50,
                    Instant.now().getEpochSecond()));
        }
        return out;
    }
}
