package com.fe.simari;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

/**
 * Usa a PokeAPI falsa (FakePokeApiResource), sem acessar a internet.
 */
@QuarkusTest
class PokemonResourceTest {

    @Test
    void listaEhPublicaERepassaPaginacao() {
        given().queryParam("limit", 5).queryParam("offset", 10)
                .when().get("/api/pokemon")
                .then().statusCode(200)
                .body("limit", equalTo(5))
                .body("offset", equalTo(10))
                .body("results[0].name", equalTo("bulbasaur"));
    }

    @Test
    void buscaPorNome() {
        given().when().get("/api/pokemon/pikachu")
                .then().statusCode(200)
                .body("id", equalTo(25))
                .body("name", equalTo("pikachu"));
    }

    @Test
    void pokemonInexistenteCaiNoFallback() {
        // a API responde 404; o @Fallback troca o erro pelo texto "Fallback"
        given().when().get("/api/pokemon/naoexiste")
                .then().statusCode(200)
                .body(equalTo(PokemonService.MSG_ERROR));
    }
}
