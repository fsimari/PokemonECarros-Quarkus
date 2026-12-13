package com.fe.simari;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import io.smallrye.jwt.build.Jwt;
import jakarta.inject.Inject;
import jakarta.annotation.security.PermitAll;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    public record LoginRequest(String usuario, String senha) {}

    public record LoginResponse(String token, String tipo, long expiraEm) {}

    @ConfigProperty(name = "smallrye.jwt.new-token.lifespan", defaultValue = "3600")
    long duracaoSegundos;

    @Inject
    Tracer tracer;

    @POST
    @Path("/login")
    @PermitAll
    public Response login(LoginRequest req) {
        if (req == null || req.usuario() == null || req.senha() == null) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }

        Span.current().setAttribute("auth.usuario", req.usuario());

        Usuario u = Usuario.findByUsername(req.usuario());
        if (u == null || !senhaConfere(req.senha(), u.senhaHash)) {
            Span.current().setAttribute("auth.resultado", "negado");
            Span.current().addEvent("Login recusado");
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        Span.current().setAttribute("auth.resultado", "ok");

        // issuer, validade e chave de assinatura vêm do application.properties
        String token = Jwt.upn(u.username)
                .groups(u.gruposComoSet())
                .jws()
                .keyId("meuKid")
                .sign();

        return Response.ok(new LoginResponse(token, "Bearer", duracaoSegundos)).build();
    }

    // Span próprio para mostrar no Jaeger quanto tempo o BCrypt leva
    private boolean senhaConfere(String senha, String hash) {
        Span span = tracer.spanBuilder("bcrypt.verificar-senha").startSpan();
        try (Scope ignored = span.makeCurrent()) {
            boolean ok = BcryptUtil.matches(senha, hash);
            span.setAttribute("auth.senha_confere", ok);
            return ok;
        } catch (RuntimeException e) {
            span.recordException(e);
            span.setStatus(StatusCode.ERROR);
            throw e;
        } finally {
            span.end();
        }
    }
}
