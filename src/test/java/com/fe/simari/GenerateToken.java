package com.fe.simari;

import io.smallrye.jwt.build.Jwt;
import org.eclipse.microprofile.jwt.Claims;

import java.util.Arrays;
import java.util.HashSet;

/**
 * Gera um token JWT assinado com src/test/resources/privateKey.pem.
 * A chave pública correspondente (kid "meuKid") está em src/main/resources/publicKey.json.
 * Rode o main pela IDE e copie o token impresso.
 */
public class GenerateToken {

    public static void main(String[] args) {
        String token = Jwt.issuer("https://quarkus.io/using-jwt-rbac") // precisa bater com mp.jwt.verify.issuer
                .upn("jdoe@quarkus.io")
                .groups(new HashSet<>(Arrays.asList("User", "Admin")))
                .claim(Claims.birthdate.name(), "2001-07-13")
                .expiresIn(3600)
                .jws()
                .keyId("meuKid")
                .sign("privateKey.pem");

        System.out.println(token);
        System.exit(0);
    }
}
