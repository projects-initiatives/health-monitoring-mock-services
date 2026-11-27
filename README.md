# Mock services for the Health Monitor assignment

Three Quarkus 4 services for monitoring. They expose standard health, metrics and traces,
and they **fail on a schedule** so the monitor has something to detect.

![Health Monitoring Mock Services architecture](architecture.svg)

<details><summary>Text version</summary>

```
OpenSky API -> flight-service :8081 --Kafka "flights"--> weather-service :8082 --REST--> city-service :8083 -> Postgres
                                                    Open-Meteo API -^
```

</details>

| Service | Role | Port |
|---|---|---|
| flight-service | polls OpenSky every 30s, publishes flights to Kafka | 8081 |
| weather-service | consumes flights, adds Open-Meteo weather, POSTs to city-service | 8082 |
| city-service | finds the nearest city (166 seeded), stores to Postgres, serves the data | 8083 |

## Run
Needs Java 21+, Maven and a running Docker/podman (Quarkus Dev Services starts Postgres and Kafka itself, no compose file needed).

### With plain Maven commands (no script)
1. Install the shared chaos module once (from this folder). Repeat it after you change `chaos-module/`:
   ```
   mvn install -pl chaos-module -DskipTests
   ```
2. Start each service in its own terminal, city first:
   ```
   cd city-service    && mvn quarkus:dev     # :8083, Postgres via Dev Services
   cd weather-service && mvn quarkus:dev     # :8082
   cd flight-service  && mvn quarkus:dev     # :8081, Kafka via Dev Services (shared with weather)
   ```
   If OpenSky rate-limits you, use synthetic flights: `mvn quarkus:dev -Dflight.mock-data=true` in `flight-service`.
3. Stop a service with `Ctrl+C` (or `q`) in its terminal. Dev Services stops the containers with it.

In dev mode code changes reload automatically, and scheduled failures use the shorter `%dev.` timings (see below).

### With the script
```
./run-all.sh                    # installs chaos-module, starts city, weather, flight; logs in logs/
FLIGHT_MOCK=true ./run-all.sh   # synthetic flights if OpenSky rate-limits you
./run-all.sh stop
```

### Build and test
`mvn install` from this folder builds `chaos-module` first, then runs every service's tests (city-service tests need Docker).
Running a single service's tests alone needs the module installed first (step 1).

## Layout: `chaos-module` is a shared library
The `/chaos` API, fault scheduler and chaos health checks live once in `chaos-module/` (package `org.project.initiatives.chaos`)
and are added to every service as a normal Maven dependency (`org.project-initiatives:chaos-module`).
Root `pom.xml` builds the module first. Running a single service alone? Install the module once: `mvn install -pl chaos-module`.
Services call `ChaosGuard` (`db()`, `kafka()`, `externalApi()`) where a dependency is used; config is `chaos.*` in each service's `application.properties`.

## What the monitor can use
| | URL |
|---|---|
| Liveness / readiness / startup | `/q/health/live`, `/q/health/ready`, `/q/health/started` (`/q/health` = all) |
| Metrics (Prometheus text) | `/q/metrics` |
| Traces | logged with the trace id in every log line (`[traceId]`) |

Custom metrics: `flight_api_calls_total`, `flight_api_errors_total`, `flight_events_published_total`, `flight_publish_errors_total`,
`weather_events_consumed_total`, `weather_events_dropped_total`, `weather_api_calls_total`, `weather_api_errors_total`,
`city_forward_total`, `city_forward_errors_total`, `city_records_saved_total`, `city_records_failed_total`, `city_records_count`,
`city_enrich_duration_seconds`, and in all services `chaos_active_faults`, plus JVM and HTTP metrics (`jvm_memory_used_bytes`, `http_server_requests_seconds_count`, ...).

Health checks by probe type:

| Service | startup | readiness | liveness |
|---|---|---|---|
| flight | `flight-config` | `flight-api`, `kafka-producer` | |
| weather | `weather-config` | `kafka-consumer`, `weather-api`, `city-service` | |
| city | `cities-loaded` | `database` | |
| all (chaos-module) | `chaos-startup` | `chaos-readiness` | `chaos-liveness` |

## OpenAPI
Every service publishes its REST API as an OpenAPI 3 document, including the `/chaos` admin API:

| | URL (change the port per service) |
|---|---|
| Spec (YAML) | `http://localhost:8083/q/openapi` |
| Spec (JSON) | `http://localhost:8083/q/openapi?format=json` |
| Swagger UI | `http://localhost:8083/q/swagger-ui` |

Flight and weather only expose `/chaos` over REST (their real work is Kafka), city-service also documents `/api/*`.
Swagger UI is also available in the built jar (`quarkus.swagger-ui.always-include=true`), so it can be used with the packaged services too.

## City-service data API
`GET /api/records?city=Zurich&page=0&size=20`, `GET /api/records/{id}`, `GET /api/cities/{name}/records`, `GET /api/stats`, `POST /api/enrich` (used by weather-service).

## Chaos API (every service)
```
curl localhost:8083/chaos                                   # active faults, next scheduled fault
curl -XPOST 'localhost:8083/chaos/DB_DOWN?duration=60s'      # inject (auto-clears after duration)
curl -XPOST 'localhost:8083/chaos/LATENCY?duration=30s&value=3000'   # value overrides the configured number
curl -XDELETE localhost:8083/chaos/DB_DOWN                  # clear one
curl -XPOST localhost:8083/chaos/reset                      # clear all
```
| Fault | Effect |
|---|---|
| `DB_DOWN` | DB calls fail (HTTP 503), `database` check DOWN (city-service) |
| `KAFKA_DOWN` | publish/consume stops, `kafka-producer`/`kafka-consumer` DOWN (flight, weather) |
| `EXTERNAL_API_DOWN` | OpenSky / Open-Meteo calls fail, check DOWN (flight, weather) |
| `STARTUP_DOWN`, `READINESS_DOWN`, `LIVENESS_DOWN` | that probe (`/q/health/started`, `/ready`, `/live`) returns 503, the others stay UP |
| `LATENCY` | business endpoints delayed by `chaos.latency-ms` (or `value`) |
| `ERRORS` | business endpoints return 500 with probability `chaos.error-rate` (or `value`) |
| `MEMORY` | holds `chaos.memory-mb` MB of heap, so JVM memory metrics rise |

`/chaos` and `/q/*` are never affected by LATENCY/ERRORS. Set `chaos.enabled=false` to turn it all off (the API then returns 404).

## Automatic failures
No trigger needed. Fault number *n* starts at `initial-delay-seconds + n * period-seconds` after the service starts, lasts `duration-seconds`, and the list rotates.
Configured in each `application.properties` as plain seconds (`chaos.schedule.initial-delay-seconds`, `chaos.schedule.period-seconds`, `chaos.schedule.duration-seconds`, `chaos.schedule.faults`):

| Service | first fault | period | duration | rotation |
|---|---|---|---|---|
| flight | 2m | 6m | 60s | KAFKA_DOWN, LATENCY, EXTERNAL_API_DOWN, MEMORY |
| weather | 3m | 6m | 60s | KAFKA_DOWN, EXTERNAL_API_DOWN, ERRORS, READINESS_DOWN |
| city | 4m | 6m | 60s | DB_DOWN, LATENCY, MEMORY, LIVENESS_DOWN |

In `quarkus:dev` the timings are shorter (`%dev.` overrides: first fault at 30/60/90 s, period 120 s, duration 30 s).
Change `chaos.schedule.*-seconds` to adjust, or `chaos.schedule.enabled=false` to switch the schedule off while keeping the manual API.
Because a dead dependency causes downstream trouble (e.g. `DB_DOWN` makes weather's `city_forward_errors_total` grow)
