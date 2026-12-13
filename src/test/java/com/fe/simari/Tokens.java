package com.fe.simari;

import io.restassured.http.ContentType;

import static io.restassured.RestAssured.given;

/**
 * Faz login pela própria API e devolve o token JWT.
 */
final class Tokens {

    private Tokens() {
    }

    static String login(String usuario, String senha) {
        return given()
                .contentType(ContentType.JSON)
                .body("{\"usuario\":\"" + usuario + "\",\"senha\":\"" + senha + "\"}")
                .when().post("/api/auth/login")
                .then().statusCode(200)
                .extract().path("token");
    }

    static String admin() {
        return login("admin", "admin123");
    }

    static String user() {
        return login("felipe", "123456");
    }
}
