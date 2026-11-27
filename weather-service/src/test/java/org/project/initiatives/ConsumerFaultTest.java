package org.project.initiatives;

import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.reactive.messaging.memory.TestingConnector;
import org.eclipse.microprofile.reactive.messaging.spi.Connector;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class ConsumerFaultTest {

    @Inject @Connector("smallrye-testing") TestingConnector connector;
    @Inject FlightConsumer consumer;

    @Test
    void kafkaFaultMakesConsumerReportDown() {
        given().post("/chaos/KAFKA_DOWN?duration=30s");
        try {
            connector.source("flights-in").deliver("{\"icao24\":\"x\",\"latitude\":1,\"longitude\":1}");
            given().get("/q/health/ready").then().statusCode(503);
        } finally {
            given().post("/chaos/reset");
        }
    }
}
