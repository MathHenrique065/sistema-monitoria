package com.lab_programacao.sistema_monitoria.security;

import com.lab_programacao.sistema_monitoria.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service
public class UsuarioDetailsService implements UserDetailsService {
    private final UsuarioRepository usuarios;

    public UsuarioDetailsService(UsuarioRepository usuarios) { this.usuarios = usuarios; }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        if (email == null) throw new UsernameNotFoundException("Credenciais inválidas");
        var usuario = usuarios.findByEmail(email.strip().toLowerCase(Locale.ROOT))
                .filter(u -> u.getSenhaHash() != null)
                .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas"));
        return new UsuarioAutenticado(usuario);
    }
}
