package com.fe.simari;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class CarroResourceTest {

    // ---------- segurança ----------

    @Test
    void semTokenDevolve401() {
        given().when().get("/api/carro").then().statusCode(401);
    }

    @Test
    void tokenInvalidoDevolve401() {
        given().auth().oauth2("token.invalido.qualquer")
                .when().get("/api/carro")
                .then().statusCode(401);
    }

    @Test
    void userNaoPodeCriar() {
        given().auth().oauth2(Tokens.user())
                .contentType(ContentType.JSON)
                .body(novoCarroJson(99, "Teste", "Proibido"))
                .when().post("/api/carro")
                .then().statusCode(403);
    }

    @Test
    void userNaoPodeApagar() {
        given().auth().oauth2(Tokens.user())
                .when().delete("/api/carro/1")
                .then().statusCode(403);
    }

    // ---------- leitura ----------

    @Test
    void listaOs50CarrosEmOrdemDePosicao() {
        List<Integer> posicoes = given().auth().oauth2(Tokens.user())
                .when().get("/api/carro")
                .then().statusCode(200)
                .body("$", hasSize(50))
                .body("[0].modelo", equalTo("Polo"))
                .extract().jsonPath().getList("posicao", Integer.class);

        for (int i = 0; i < posicoes.size(); i++) {
            assertEquals(i + 1, posicoes.get(i));
        }
    }

    @Test
    void buscaPorId() {
        given().auth().oauth2(Tokens.user())
                .when().get("/api/carro/5")
                .then().statusCode(200)
                .body("marca", equalTo("Chevrolet"))
                .body("modelo", equalTo("Onix"))
                .body("categoria", equalTo("Hatch"))
                .body("emplacamentos", equalTo(82824));
    }

    @Test
    void idInexistenteDevolve404() {
        given().auth().oauth2(Tokens.user())
                .when().get("/api/carro/9999")
                .then().statusCode(404);
    }

    @Test
    void findByMarcaIgnoraMaiusculas() {
        given().auth().oauth2(Tokens.user())
                .queryParam("marca", "fiat")
                .when().get("/api/carro/findByMarca")
                .then().statusCode(200)
                .body("modelo", contains("Argo", "Mobi", "Pulse", "Fastback", "Cronos"))
                .body("marca", everyItem(equalTo("Fiat")));
    }

    @Test
    void findByCategoria() {
        given().auth().oauth2(Tokens.user())
                .queryParam("categoria", "Minivan")
                .when().get("/api/carro/findByCategoria")
                .then().statusCode(200)
                .body("$", hasSize(1))
                .body("[0].modelo", equalTo("Spin"));
    }

    // ---------- pesquisa ----------

    @Test
    void pesquisaCombinaFiltros() {
        given().auth().oauth2(Tokens.user())
                .queryParam("marca", "volks")
                .queryParam("categoria", "SUV")
                .when().get("/api/carro/pesquisa")
                .then().statusCode(200)
                .body("modelo", contains("Tera", "T-Cross", "Nivus", "Taos"));
    }

    @Test
    void pesquisaPorFaixaDeEmplacamentos() {
        given().auth().oauth2(Tokens.user())
                .queryParam("emplacamentosMin", 80000)
                .queryParam("emplacamentosMax", 90000)
                .when().get("/api/carro/pesquisa")
                .then().statusCode(200)
                .body("$", hasSize(4))
                .body("emplacamentos", everyItem(greaterThanOrEqualTo(80000)))
                .body("emplacamentos", everyItem(lessThanOrEqualTo(90000)));
    }

    @Test
    void pesquisaOrdenaDecrescente() {
        given().auth().oauth2(Tokens.user())
                .queryParam("posicaoMax", 3)
                .queryParam("ordenarPor", "posicao")
                .queryParam("direcao", "desc")
                .when().get("/api/carro/pesquisa")
                .then().statusCode(200)
                .body("posicao", contains(3, 2, 1));
    }

    @Test
    void pesquisaComOrdenacaoInvalidaDevolve400() {
        given().auth().oauth2(Tokens.user())
                .queryParam("ordenarPor", "id; drop table Carro")
                .when().get("/api/carro/pesquisa")
                .then().statusCode(400);
    }

    // ---------- escrita (Admin) ----------

    @Test
    void adminCriaAlteraEApaga() {
        String token = Tokens.admin();

        // cria
        Integer id = given().auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(novoCarroJson(51, "Teste", "Modelo X"))
                .when().post("/api/carro")
                .then().statusCode(200)
                .body("id", notNullValue())
                .body("modelo", equalTo("Modelo X"))
                .extract().path("id");

        // altera
        given().auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body("{\"id\":" + id + ",\"posicao\":51,\"marca\":\"Teste\",\"modelo\":\"Modelo Y\","
                        + "\"categoria\":\"Sedan\",\"emplacamentos\":1234}")
                .when().put("/api/carro")
                .then().statusCode(200)
                .body("modelo", equalTo("Modelo Y"))
                .body("categoria", equalTo("Sedan"));

        given().auth().oauth2(token)
                .when().get("/api/carro/" + id)
                .then().statusCode(200)
                .body("modelo", equalTo("Modelo Y"));

        // apaga
        given().auth().oauth2(token)
                .when().delete("/api/carro/" + id)
                .then().statusCode(204);

        given().auth().oauth2(token)
                .when().get("/api/carro/" + id)
                .then().statusCode(404);
    }

    @Test
    void alterarInexistenteDevolve404() {
        given().auth().oauth2(Tokens.admin())
                .contentType(ContentType.JSON)
                .body("{\"id\":9999,\"posicao\":1,\"marca\":\"X\",\"modelo\":\"Y\",\"categoria\":\"SUV\",\"emplacamentos\":1}")
                .when().put("/api/carro")
                .then().statusCode(404);
    }

    @Test
    void apagarInexistenteDevolve404() {
        given().auth().oauth2(Tokens.admin())
                .when().delete("/api/carro/9999")
                .then().statusCode(404);
    }

    private static String novoCarroJson(int posicao, String marca, String modelo) {
        return "{\"posicao\":" + posicao + ",\"marca\":\"" + marca + "\",\"modelo\":\"" + modelo
                + "\",\"categoria\":\"Hatch\",\"emplacamentos\":100}";
    }
}
