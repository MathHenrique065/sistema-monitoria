package com.lab_programacao.sistema_monitoria.security;

import com.lab_programacao.sistema_monitoria.entity.Usuario;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import java.util.List;

public final class UsuarioAutenticado extends User {
    private final Long id;

    public UsuarioAutenticado(Usuario usuario) {
        super(usuario.getEmail(), usuario.getSenhaHash(),
                List.of(new SimpleGrantedAuthority(usuario.isAdministrador() ? "ROLE_ADMIN" : "ROLE_USUARIO")));
        this.id = usuario.getId();
    }

    public Long getId() { return id; }
}
