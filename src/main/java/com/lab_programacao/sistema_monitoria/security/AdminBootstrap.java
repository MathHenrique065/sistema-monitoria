package com.lab_programacao.sistema_monitoria.security;

import com.lab_programacao.sistema_monitoria.entity.Usuario;
import com.lab_programacao.sistema_monitoria.repository.UsuarioRepository;
import com.lab_programacao.sistema_monitoria.service.UsuarioService;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.bootstrap-admin.enabled", havingValue = "true")
public class AdminBootstrap implements ApplicationRunner {
    private final UsuarioRepository repository;
    private final UsuarioService usuarios;
    private final String email;
    private final String senha;

    public AdminBootstrap(UsuarioRepository repository, UsuarioService usuarios,
            @Value("${app.bootstrap-admin.email:}") String email,
            @Value("${app.bootstrap-admin.senha:}") String senha) {
        this.repository = repository;
        this.usuarios = usuarios;
        this.email = email;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var existente = repository.findByEmail(email.strip().toLowerCase(Locale.ROOT));
        if (existente.isPresent()) {
            if (!existente.get().isAdministrador())
                throw new IllegalStateException("Bootstrap recusado: e-mail já pertence a uma conta não administrativa");
            return;
        }
        Usuario admin = (email.contains("@") && senha != null && senha.length() >= 12)
                ? usuarios.cadastrar("Administrador", email, senha)
                : usuarios.cadastrarAdministradorBootstrap("Administrador", email, senha);
        admin.habilitarAdministrador();
        repository.save(admin);
    }
}
