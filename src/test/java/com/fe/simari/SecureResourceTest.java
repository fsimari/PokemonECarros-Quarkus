package com.fe.simari;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;

@QuarkusTest
class SecureResourceTest {

    @Test
    void permitAllSemTokenEhAnonimo() {
        given().when().get("/api/secure/permit-all")
                .then().statusCode(200)
                .body(containsString("hello anonymous"));
    }

    @Test
    void permitAllComTokenMostraUsuario() {
        given().auth().oauth2(Tokens.user())
                .when().get("/api/secure/permit-all")
                .then().statusCode(200)
                .body(containsString("hello felipe"))
                .body(containsString("authScheme: Bearer"));
    }

    @Test
    void rolesAllowedSemTokenDevolve401() {
        given().when().get("/api/secure/roles-allowed")
                .then().statusCode(401);
    }

    @Test
    void rolesAllowedComTokenDoLoginNaoTemBirthdate() {
        given().auth().oauth2(Tokens.admin())
                .when().get("/api/secure/claim")
                .then().statusCode(200)
                .body(containsString("hello admin"))
                .body(containsString("birthdate: null"));
    }
}
