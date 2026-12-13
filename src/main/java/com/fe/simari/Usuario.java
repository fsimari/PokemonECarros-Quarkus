package com.fe.simari;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Entity
public class Usuario extends PanacheEntityBase {

    @Id
    public String username;

    // Guarda só o hash BCrypt, nunca a senha em texto
    public String senhaHash;

    // Grupos separados por vírgula, ex.: "User,Admin"
    public String grupos;

    public Set<String> gruposComoSet() {
        return new HashSet<>(Arrays.asList(grupos.split(",")));
    }

    public static Usuario findByUsername(String username) {
        return findById(username);
    }
}
