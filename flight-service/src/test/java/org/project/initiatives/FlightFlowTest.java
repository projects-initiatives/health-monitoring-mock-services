package org.project.initiatives;

import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.reactive.messaging.memory.TestingConnector;
import org.eclipse.microprofile.reactive.messaging.spi.Connector;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class FlightFlowTest {

    @Inject @Connector("smallrye-testing") TestingConnector connector;
    @Inject FlightPoller poller;

    @BeforeEach
    void reset() {
        connector.sink("flights-out").clear();
        given().post("/chaos/reset");
    }

    @Test
    void publishesFlightsToKafka() {
        poller.poll();
        assertFalse(connector.sink("flights-out").sent().isEmpty());
        assertTrue(connector.sink("flights-out").sent().get(0).getPayload().toString().contains("icao24"));
    }

    @Test
    void kafkaFaultStopsPublishingAndTurnsReadinessDown() {
        given().post("/chaos/KAFKA_DOWN?duration=30s");
        poller.poll();
        assertTrue(connector.sink("flights-out").sent().isEmpty());
        given().get("/q/health/ready").then().statusCode(503);
    }

    @Test
    void externalApiFaultTurnsReadinessDown() {
        given().post("/chaos/EXTERNAL_API_DOWN?duration=30s");
        poller.poll();
        given().get("/q/health/ready").then().statusCode(503);
    }
}
