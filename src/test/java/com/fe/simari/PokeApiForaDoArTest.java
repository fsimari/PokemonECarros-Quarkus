package com.fe.simari;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

/**
 * Simula a PokeAPI fora do ar: o REST Client aponta para uma porta sem nada.
 * Testa o @Fallback de verdade e o readiness check indo para DOWN.
 */
@QuarkusTest
@TestProfile(PokeApiForaDoArTest.ApiForaDoAr.class)
class PokeApiForaDoArTest {

    public static class ApiForaDoAr implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("quarkus.rest-client.\"com.fe.simari.PokemonService\".url", "http://localhost:1");
        }
    }

    @Test
    void listaDevolveFallback() {
        given().when().get("/api/pokemon")
                .then().statusCode(200)
                .body(equalTo(PokemonService.MSG_ERROR));
    }

    @Test
    void buscaDevolveFallback() {
        given().when().get("/api/pokemon/pikachu")
                .then().statusCode(200)
                .body(equalTo(PokemonService.MSG_ERROR));
    }

    @Test
    void readinessFicaDown() {
        given().when().get("/q/health/ready")
                .then().statusCode(503)
                .body("status", equalTo("DOWN"))
                .body("checks.status", hasItem("DOWN"));
    }

    @Test
    void livenessContinuaUp() {
        given().when().get("/q/health/live")
                .then().statusCode(200)
                .body("status", equalTo("UP"));
    }
}
