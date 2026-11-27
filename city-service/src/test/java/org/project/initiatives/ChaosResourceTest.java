package org.project.initiatives;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class ChaosResourceTest {

    @AfterEach
    void cleanup() {
        given().post("/chaos/reset");
    }

    @Test
    void healthIsUpByDefault() {
        given().get("/q/health/ready").then().statusCode(200).body("status", is("UP"));
        given().get("/q/health/live").then().statusCode(200).body("status", is("UP"));
    }

    @Test
    void readinessFaultTurnsReadinessDownAndCanBeCleared() {
        given().post("/chaos/READINESS_DOWN?duration=30s").then().statusCode(200)
                .body("active.READINESS_DOWN.remainingSeconds", greaterThan(0));
        given().get("/q/health/ready").then().statusCode(503).body("status", is("DOWN"));
        given().get("/q/health/live").then().statusCode(200);

        given().delete("/chaos/READINESS_DOWN").then().statusCode(200).body("active", anEmptyMap());
        given().get("/q/health/ready").then().statusCode(200);
    }

    @Test
    void startupFaultTurnsOnlyStartupDown() {
        given().get("/q/health/started").then().statusCode(200).body("status", is("UP"));
        given().post("/chaos/STARTUP_DOWN?duration=30s").then().statusCode(200);
        given().get("/q/health/started").then().statusCode(503).body("status", is("DOWN"));
        given().get("/q/health/ready").then().statusCode(200);
        given().get("/q/health/live").then().statusCode(200);
        given().delete("/chaos/STARTUP_DOWN");
        given().get("/q/health/started").then().statusCode(200);
    }

    @Test
    void livenessFaultTurnsLivenessDown() {
        given().post("/chaos/liveness_down?duration=30s").then().statusCode(200);
        given().get("/q/health/live").then().statusCode(503);
    }

    @Test
    void faultExpiresOnItsOwn() throws InterruptedException {
        given().post("/chaos/READINESS_DOWN?duration=1s").then().statusCode(200);
        Thread.sleep(2500);
        given().get("/q/health/ready").then().statusCode(200);
    }

    @Test
    void metricsAreExposed() {
        given().get("/q/metrics").then().statusCode(200).body(containsString("chaos_active_faults"));
    }

    @Test
    void invalidInputIsRejected() {
        given().post("/chaos/NOPE").then().statusCode(400);
        given().post("/chaos/READINESS_DOWN?duration=abc").then().statusCode(400);
    }

    @Test
    void statusListsScheduleAndFaults() {
        given().get("/chaos").then().statusCode(200)
                .body("available", hasItem("DB_DOWN"))
                .body("schedule.faults", not(empty()));
    }

    @Test
    void openApiDocumentsChaosEndpoints() {
        given().get("/q/openapi?format=json").then().statusCode(200)
                .body("paths.'/chaos'.get.summary", is("Chaos status"))
                .body("paths.'/chaos/{fault}'.post.summary", is("Activate a fault"));
        given().get("/q/openapi?format=json").then().statusCode(200)
                .body("paths.'/api/records'.get.summary", is("List records"));
    }
}
