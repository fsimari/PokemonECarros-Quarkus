package com.fe.simari;

import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

/**
 * PokeAPI falsa, só existe nos testes. No perfil de teste o REST Client
 * PokemonService aponta para cá (ver %test no application.properties),
 * para os testes não dependerem da internet.
 */
@Path("/fake-pokeapi/pokemon")
@Produces(MediaType.APPLICATION_JSON)
public class FakePokeApiResource {

    @GET
    public String listar(@QueryParam("limit") @DefaultValue("20") int limit,
                         @QueryParam("offset") @DefaultValue("0") int offset) {
        return "{\"count\":1302,\"limit\":" + limit + ",\"offset\":" + offset
                + ",\"results\":[{\"name\":\"bulbasaur\"}]}";
    }

    @GET
    @Path("/{nome}")
    public String buscar(@PathParam("nome") String nome) {
        if ("pikachu".equals(nome) || "25".equals(nome)) {
            return "{\"id\":25,\"name\":\"pikachu\"}";
        }
        throw new NotFoundException();
    }
}
