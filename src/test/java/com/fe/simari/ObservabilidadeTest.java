package com.fe.simari;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;

/**
 * Health checks, métricas e OpenAPI.
 */
@QuarkusTest
class ObservabilidadeTest {

    @Test
    void healthEstaUp() {
        given().when().get("/q/health")
                .then().statusCode(200)
                .body("status", equalTo("UP"))
                .body("checks.name", hasItems("Liveness Check", "OK"));
    }

    @Test
    void readinessUpComPokeApiRespondendo() {
        given().when().get("/q/health/ready")
                .then().statusCode(200)
                .body("status", equalTo("UP"));
    }

    @Test
    void metricasPrometheusExpostas() {
        // gera ao menos uma requisição para aparecer nas métricas HTTP
        given().when().get("/api/hello").then().statusCode(200);

        given().when().get("/q/metrics")
                .then().statusCode(200)
                .body(containsString("jvm_memory_used_bytes"))
                .body(containsString("http_server_requests_seconds_count"));
    }

    @Test
    void openApiDocumentaLoginESeguranca() {
        given().queryParam("format", "json")
                .when().get("/q/openapi")
                .then().statusCode(200)
                .body("info.title", equalTo("PokemonECarros-quarkus"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/auth/login"))
                .body("components.securitySchemes", org.hamcrest.Matchers.hasKey("jwt"));
    }
}
