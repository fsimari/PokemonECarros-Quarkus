package com.fe.simari;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;

/**
 * Cria usuários de exemplo ao subir a aplicação.
 */
@ApplicationScoped
public class UsuarioSeed {

    @Transactional
    void onStart(@Observes StartupEvent ev) {
        criar("admin", "admin123", "User,Admin");
        criar("felipe", "123456", "User");
    }

    private void criar(String username, String senha, String grupos) {
        if (Usuario.findByUsername(username) != null) {
            return;
        }
        Usuario u = new Usuario();
        u.username = username;
        u.senhaHash = BcryptUtil.bcryptHash(senha);
        u.grupos = grupos;
        u.persist();
    }
}
