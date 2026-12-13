package com.fe.simari;

import io.opentelemetry.api.trace.Span;
import io.quarkus.panache.common.Sort;
import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Leitura: User ou Admin. Criar, alterar e apagar: só Admin.
@Path("/carro")
@RolesAllowed({"User", "Admin"})
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CarroResource {

    // Lista todos, em ordem de posição no ranking
    @GET
    public List<Carro> getCarros() {
        List<Carro> carros = Carro.listarPorPosicao();
        Span.current().setAttribute("carro.quantidade", carros.size());
        return carros;
    }

    // Pesquisa com todos os campos como filtros opcionais (combináveis)
    @GET
    @Path("pesquisa")
    @Operation(summary = "Pesquisar carros",
            description = "Todos os filtros são opcionais e podem ser combinados. Marca e modelo buscam por parte do texto, sem diferenciar maiúsculas.")
    public List<Carro> pesquisar(
            @Parameter(description = "Id do carro")
            @QueryParam("id") Long id,

            @Parameter(description = "Posição exata no ranking")
            @QueryParam("posicao") Integer posicao,

            @Parameter(description = "Posição mínima no ranking")
            @QueryParam("posicaoMin") Integer posicaoMin,

            @Parameter(description = "Posição máxima no ranking")
            @QueryParam("posicaoMax") Integer posicaoMax,

            @Parameter(description = "Marca (parte do nome)")
            @QueryParam("marca") String marca,

            @Parameter(description = "Modelo (parte do nome)")
            @QueryParam("modelo") String modelo,

            @Parameter(description = "Categoria",
                    schema = @Schema(type = SchemaType.STRING,
                            enumeration = {"Hatch", "SUV", "Sedan", "Entrada", "Minivan"}))
            @QueryParam("categoria") String categoria,

            @Parameter(description = "Emplacamentos mínimos")
            @QueryParam("emplacamentosMin") Integer emplacamentosMin,

            @Parameter(description = "Emplacamentos máximos")
            @QueryParam("emplacamentosMax") Integer emplacamentosMax,

            @Parameter(description = "Campo para ordenar",
                    schema = @Schema(type = SchemaType.STRING, defaultValue = "posicao",
                            enumeration = {"posicao", "marca", "modelo", "categoria", "emplacamentos"}))
            @QueryParam("ordenarPor") @DefaultValue("posicao") String ordenarPor,

            @Parameter(description = "Direção da ordenação",
                    schema = @Schema(type = SchemaType.STRING, defaultValue = "asc",
                            enumeration = {"asc", "desc"}))
            @QueryParam("direcao") @DefaultValue("asc") String direcao) {

        StringBuilder where = new StringBuilder("1 = 1");
        Map<String, Object> params = new HashMap<>();
        Span span = Span.current();

        if (id != null) {
            where.append(" and id = :id");
            params.put("id", id);
        }
        if (posicao != null) {
            where.append(" and posicao = :posicao");
            params.put("posicao", posicao);
        }
        if (posicaoMin != null) {
            where.append(" and posicao >= :posicaoMin");
            params.put("posicaoMin", posicaoMin);
        }
        if (posicaoMax != null) {
            where.append(" and posicao <= :posicaoMax");
            params.put("posicaoMax", posicaoMax);
        }
        if (marca != null && !marca.isBlank()) {
            where.append(" and lower(marca) like :marca");
            params.put("marca", "%" + marca.toLowerCase() + "%");
        }
        if (modelo != null && !modelo.isBlank()) {
            where.append(" and lower(modelo) like :modelo");
            params.put("modelo", "%" + modelo.toLowerCase() + "%");
        }
        if (categoria != null && !categoria.isBlank()) {
            where.append(" and lower(categoria) = :categoria");
            params.put("categoria", categoria.toLowerCase());
        }
        if (emplacamentosMin != null) {
            where.append(" and emplacamentos >= :emplacamentosMin");
            params.put("emplacamentosMin", emplacamentosMin);
        }
        if (emplacamentosMax != null) {
            where.append(" and emplacamentos <= :emplacamentosMax");
            params.put("emplacamentosMax", emplacamentosMax);
        }

        // Só aceita campos conhecidos, para não montar ordenação com texto livre
        if (!CAMPOS_ORDENACAO.contains(ordenarPor)) {
            throw new BadRequestException("ordenarPor inválido: " + ordenarPor);
        }
        Sort sort = "desc".equalsIgnoreCase(direcao)
                ? Sort.descending(ordenarPor)
                : Sort.ascending(ordenarPor);

        List<Carro> carros = Carro.list(where.toString(), sort, params);

        params.forEach((k, v) -> span.setAttribute("carro.filtro." + k, String.valueOf(v)));
        span.setAttribute("carro.ordenacao", ordenarPor + " " + direcao);
        span.setAttribute("carro.quantidade", carros.size());
        return carros;
    }

    private static final Set<String> CAMPOS_ORDENACAO =
            Set.of("posicao", "marca", "modelo", "categoria", "emplacamentos");

    @GET
    @Path("{id}")
    public Carro getCarro(@PathParam("id") Long id) {
        Span.current().setAttribute("carro.id", id);
        Carro carro = Carro.findById(id);
        if (carro == null) {
            throw new NotFoundException("Carro não encontrado");
        }
        return carro;
    }

    // Ex.: /carro/findByMarca?marca=Fiat
    @GET
    @Path("findByMarca")
    public List<Carro> findByMarca(@QueryParam("marca") String marca) {
        List<Carro> carros = Carro.findByMarca(marca);
        Span.current()
                .setAttribute("carro.filtro.marca", marca)
                .setAttribute("carro.quantidade", carros.size());
        return carros;
    }

    // Ex.: /carro/findByCategoria?categoria=SUV
    @GET
    @Path("findByCategoria")
    public List<Carro> findByCategoria(@QueryParam("categoria") String categoria) {
        List<Carro> carros = Carro.findByCategoria(categoria);
        Span.current()
                .setAttribute("carro.filtro.categoria", categoria)
                .setAttribute("carro.quantidade", carros.size());
        return carros;
    }

    @POST
    @RolesAllowed("Admin")
    @Transactional
    public Carro createCarro(Carro carro) {
        carro.id = null;
        carro.persist();
        Span.current().setAttribute("carro.id", carro.id);
        return carro;
    }

    @PUT
    @RolesAllowed("Admin")
    @Transactional
    public Carro updateCarro(Carro carro) {
        Carro c = Carro.findById(carro.id);
        if (c == null) {
            throw new NotFoundException("Carro não encontrado");
        }
        c.posicao = carro.posicao;
        c.marca = carro.marca;
        c.modelo = carro.modelo;
        c.categoria = carro.categoria;
        c.emplacamentos = carro.emplacamentos;
        Span.current().setAttribute("carro.id", c.id);
        return c;
    }

    @DELETE
    @RolesAllowed("Admin")
    @Path("{id}")
    @Transactional
    public void deleteCarro(@PathParam("id") Long id) {
        Span.current().setAttribute("carro.id", id);
        if (!Carro.deleteById(id)) {
            throw new NotFoundException("Carro não encontrado");
        }
    }
}
