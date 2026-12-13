package com.fe.simari;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class AuthResourceTest {

    @Test
    void loginValidoDevolveToken() {
        given()
                .contentType(ContentType.JSON)
                .body("{\"usuario\":\"admin\",\"senha\":\"admin123\"}")
                .when().post("/api/auth/login")
                .then()
                .statusCode(200)
                .body("token", notNullValue())
                .body("tipo", equalTo("Bearer"))
                .body("expiraEm", equalTo(3600));
    }

    @Test
    void tokenTrazUsuarioGruposEIssuer() {
        String payload = decodificarPayload(Tokens.admin());

        assertTrue(payload.contains("\"upn\":\"admin\""), payload);
        assertTrue(payload.contains("\"Admin\""), payload);
        assertTrue(payload.contains("\"User\""), payload);
        assertTrue(payload.contains("\"iss\":\"https://quarkus.io/using-jwt-rbac\""), payload);
    }

    @Test
    void senhaErradaDevolve401() {
        given()
                .contentType(ContentType.JSON)
                .body("{\"usuario\":\"admin\",\"senha\":\"errada\"}")
                .when().post("/api/auth/login")
                .then().statusCode(401);
    }

    @Test
    void usuarioInexistenteDevolve401() {
        given()
                .contentType(ContentType.JSON)
                .body("{\"usuario\":\"ninguem\",\"senha\":\"123\"}")
                .when().post("/api/auth/login")
                .then().statusCode(401);
    }

    @Test
    void camposFaltandoDevolve400() {
        given()
                .contentType(ContentType.JSON)
                .body("{\"usuario\":\"admin\"}")
                .when().post("/api/auth/login")
                .then().statusCode(400);
    }

    private static String decodificarPayload(String token) {
        String payload = token.split("\\.")[1];
        return new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8);
    }
}
