package org.project.initiatives;

import org.project.initiatives.client.CityClient;
import org.project.initiatives.client.OpenMeteoClient;
import org.project.initiatives.model.EnrichedFlightWeather;
import org.project.initiatives.model.FlightEvent;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.smallrye.reactive.messaging.annotations.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;
import org.project.initiatives.chaos.health.ChaosGuard;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

/** Kafka flights -> Open-Meteo weather -> REST to city-service. */
@ApplicationScoped
public class FlightConsumer {

    private static final Logger LOG = Logger.getLogger(FlightConsumer.class);

    private final OpenMeteoClient openMeteo;
    private final CityClient city;
    private final JsonMapper mapper;
    private final ChaosGuard chaos;

    /** Outcome of the last call to a dependency, read by the health checks. */
    public record CallStatus(boolean ok, String message, Instant at) { }
    private final AtomicReference<CallStatus> lastConsume = new AtomicReference<>();
    private final AtomicReference<CallStatus> lastWeather = new AtomicReference<>();
    private final AtomicReference<CallStatus> lastCity = new AtomicReference<>();

    private final Counter consumed, consumeDropped, weatherCalls, weatherErrors, cityForwarded, cityErrors;

    FlightConsumer(@RestClient OpenMeteoClient openMeteo, @RestClient CityClient city,
                   JsonMapper mapper, ChaosGuard chaos, MeterRegistry registry) {
        this.openMeteo = openMeteo;
        this.city = city;
        this.mapper = mapper;
        this.chaos = chaos;
        consumed = registry.counter("weather_events_consumed_total");
        consumeDropped = registry.counter("weather_events_dropped_total");
        weatherCalls = registry.counter("weather_api_calls_total");
        weatherErrors = registry.counter("weather_api_errors_total");
        cityForwarded = registry.counter("city_forward_total");
        cityErrors = registry.counter("city_forward_errors_total");
    }

    public CallStatus lastConsume() { return lastConsume.get(); }
    public CallStatus lastWeather() { return lastWeather.get(); }
    public CallStatus lastCity() { return lastCity.get(); }

    @Incoming("flights-in")
    @Blocking
    public void onFlight(String json) {
        try {
            chaos.kafka(); // KAFKA_DOWN: the consumer does not process anything
        } catch (Exception e) {
            consumeDropped.increment();
            lastConsume.set(new CallStatus(false, e.getMessage(), Instant.now()));
            return;
        }
        consumed.increment();
        lastConsume.set(new CallStatus(true, "ok", Instant.now()));

        FlightEvent flight;
        try {
            flight = mapper.readValue(json, FlightEvent.class);
        } catch (Exception e) {
            LOG.warnf("Ignoring malformed flight message: %s", e.getMessage());
            return;
        }

        EnrichedFlightWeather.Weather weather;
        weatherCalls.increment();
        try {
            chaos.externalApi();
            JsonNode cur = openMeteo.current(flight.latitude(), flight.longitude(),
                    "temperature_2m,wind_speed_10m,weather_code").path("current");
            weather = new EnrichedFlightWeather.Weather(
                    cur.path("temperature_2m").asDouble(), cur.path("wind_speed_10m").asDouble(),
                    cur.path("weather_code").asInt());
            lastWeather.set(new CallStatus(true, "ok", Instant.now()));
        } catch (Exception e) {
            weatherErrors.increment();
            lastWeather.set(new CallStatus(false, e.getMessage(), Instant.now()));
            LOG.warnf("Weather API call failed: %s", e.getMessage());
            return;
        }

        try {
            city.enrich(new EnrichedFlightWeather(flight, weather));
            cityForwarded.increment();
            lastCity.set(new CallStatus(true, "ok", Instant.now()));
        } catch (Exception e) {
            cityErrors.increment();
            lastCity.set(new CallStatus(false, e.getMessage(), Instant.now()));
            LOG.warnf("Forwarding to city-service failed: %s", e.getMessage());
        }
    }
}
