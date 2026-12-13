package com.fe.simari;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(baseUri = "https://pokeapi.co/api/v2/")
public interface PokemonService {

    public static final String MSG_ERROR = "Fallback";

    // Lista paginada: /pokemon?limit=20&offset=0
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Path("/pokemon")
    @Timeout(value = 3000L)
    @Fallback(fallbackMethod = "getPokemonsFallback")
    @CircuitBreaker(
            requestVolumeThreshold = 2,
            failureRatio = .5,
            delay = 3000L,
            successThreshold = 2
    )
    public String getPokemons(@QueryParam("limit") int limit, @QueryParam("offset") int offset);

    // Um pokémon pelo nome ou número: /pokemon/pikachu
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Path("/pokemon/{nome}")
    @Timeout(value = 3000L)
    @Fallback(fallbackMethod = "getPokemonFallback")
    public String getPokemon(@PathParam("nome") String nome);

    default String getPokemonsFallback(int limit, int offset) {
        return MSG_ERROR;
    }

    default String getPokemonFallback(String nome) {
        return MSG_ERROR;
    }
}
