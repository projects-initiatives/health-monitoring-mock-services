package org.project.initiatives.chaos.model;

/** Failure modes that can be injected into a service. */
public enum Fault {
    /** Database calls fail and the DB health check reports DOWN. */
    DB_DOWN,
    /** Kafka produce/consume stops and the Kafka health check reports DOWN. */
    KAFKA_DOWN,
    /** The startup probe (/q/health/started) reports DOWN. */
    STARTUP_DOWN,
    /** The readiness probe (/q/health/ready) reports DOWN. */
    READINESS_DOWN,
    /** The liveness probe (/q/health/live) reports DOWN. */
    LIVENESS_DOWN,
    /** Every REST request is delayed by chaos.latency-ms. */
    LATENCY,
    /** REST requests fail with HTTP 500 with probability chaos.error-rate. */
    ERRORS,
    /** Holds chaos.memory-mb of heap so JVM memory metrics rise. */
    MEMORY,
    /** Calls to the external API (OpenSky / Open-Meteo) fail. */
    EXTERNAL_API_DOWN
}
