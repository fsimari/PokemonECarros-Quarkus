package com.fe.simari;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.eclipse.microprofile.rest.client.inject.RestClient;

@Readiness
public class ReadinessCheck implements HealthCheck {

    @RestClient
    PokemonService pokemonService;

    @Override
    public HealthCheckResponse call() {

        if (pokemonService.getPokemons(1, 0)
                .contains(PokemonService.MSG_ERROR)) {

            return HealthCheckResponse.down("ERROR");

        } else {

            return HealthCheckResponse.up("OK");
        }
    }
}