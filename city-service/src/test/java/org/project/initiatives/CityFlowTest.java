package org.project.initiatives;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class CityFlowTest {

    static final String BODY = """
            {"flight":{"icao24":"abc123","callsign":"SWR1","originCountry":"Switzerland",
              "latitude":47.40,"longitude":8.55,"altitude":9000,"velocity":230,"timestamp":1700000000},
             "weather":{"temperatureC":4.5,"windSpeedKmh":12.0,"weatherCode":3}}""";

    @AfterEach
    void cleanup() {
        given().post("/chaos/reset");
    }

    @Test
    void enrichesWithNearestCityAndExposesIt() {
        given().contentType("application/json").body(BODY).post("/api/enrich")
                .then().statusCode(201).body("nearestCity", is("Zurich"));
        given().get("/api/records?city=zurich").then().statusCode(200).body("size()", greaterThan(0));
        given().get("/api/stats").then().statusCode(200).body("city", hasItem("Zurich"));
    }

    @Test
    void dbFaultReturns503AndReadinessGoesDown() {
        given().post("/chaos/DB_DOWN?duration=30s");
        given().contentType("application/json").body(BODY).post("/api/enrich").then().statusCode(503);
        given().get("/api/records").then().statusCode(503);
        given().get("/q/health/ready").then().statusCode(503);
        given().delete("/chaos/DB_DOWN");
        given().get("/q/health/ready").then().statusCode(200);
    }
}
