package com.fe.simari;

import io.opentelemetry.api.trace.Span;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RestClient;

@Path("/pokemon")
@Produces(MediaType.APPLICATION_JSON)
public class PokemonResource {

    @RestClient
    PokemonService pokemonService;

    @GET
    public String getPokemons(@QueryParam("limit") @DefaultValue("20") int limit,
                              @QueryParam("offset") @DefaultValue("0") int offset) {
        Span.current()
                .setAttribute("pokemon.limit", limit)
                .setAttribute("pokemon.offset", offset);
        return registrarFallback(pokemonService.getPokemons(limit, offset));
    }

    @GET
    @Path("/{nome}")
    public String getPokemon(@PathParam("nome") String nome) {
        Span.current().setAttribute("pokemon.nome", nome);
        return registrarFallback(pokemonService.getPokemon(nome));
    }

    private String registrarFallback(String resposta) {
        boolean fallback = PokemonService.MSG_ERROR.equals(resposta);
        Span.current().setAttribute("pokemon.fallback", fallback);
        if (fallback) {
            Span.current().addEvent("PokeAPI indisponível, usando fallback");
        }
        return resposta;
    }
}
