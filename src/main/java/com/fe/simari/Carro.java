package com.fe.simari;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import io.quarkus.panache.common.Sort;
import jakarta.persistence.Entity;

import java.util.List;

/**
 * Carro do ranking de mais vendidos (Fenabrave, acumulado jan-nov/2026).
 */
@Entity
public class Carro extends PanacheEntity {

    public int posicao;
    public String marca;
    public String modelo;
    public String categoria;
    public int emplacamentos;

    public static List<Carro> listarPorPosicao() {
        return listAll(Sort.by("posicao"));
    }

    public static List<Carro> findByMarca(String marca) {
        return list("lower(marca) = lower(?1)", Sort.by("posicao"), marca);
    }

    public static List<Carro> findByCategoria(String categoria) {
        return list("lower(categoria) = lower(?1)", Sort.by("posicao"), categoria);
    }
}
