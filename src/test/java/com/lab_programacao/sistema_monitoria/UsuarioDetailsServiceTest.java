package com.lab_programacao.sistema_monitoria;

import com.lab_programacao.sistema_monitoria.entity.Usuario;
import com.lab_programacao.sistema_monitoria.repository.UsuarioRepository;
import com.lab_programacao.sistema_monitoria.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioDetailsServiceTest {
    private final UsuarioRepository repository = mock(UsuarioRepository.class);
    private final UsuarioDetailsService service = new UsuarioDetailsService(repository);
    @Test void normalizaEmailERetornaIdentidadeSemPapelGlobalDeTurma() {
        var u = new Usuario("P", "p@ufma.br");
        u.definirSenhaHash("hash"); u.habilitarProfessor();
        org.springframework.test.util.ReflectionTestUtils.setField(u, "id", 7L);
        when(repository.findByEmail("p@ufma.br")).thenReturn(Optional.of(u));
        var principal = (UsuarioAutenticado) service.loadUserByUsername(" P@UFMA.BR ");
        assertThat(principal.getId()).isEqualTo(7L);
        assertThat(principal.getAuthorities()).extracting("authority").containsExactly("ROLE_USUARIO");
    }
    @Test void usuarioAusenteESemSenhaProduzemErroGenerico() {
        assertThatThrownBy(() -> service.loadUserByUsername("a@ufma.br"))
            .isInstanceOf(UsernameNotFoundException.class).hasMessage("Credenciais inválidas");
        when(repository.findByEmail("a@ufma.br")).thenReturn(Optional.of(new Usuario("A", "a@ufma.br")));
        assertThatThrownBy(() -> service.loadUserByUsername("a@ufma.br"))
            .isInstanceOf(UsernameNotFoundException.class).hasMessage("Credenciais inválidas");
    }
    @Test void administradorRecebeAutoridadeAdministrativa() {
        var u = new Usuario("Admin", "a@ufma.br"); u.definirSenhaHash("hash"); u.habilitarAdministrador();
        when(repository.findByEmail("a@ufma.br")).thenReturn(Optional.of(u));
        assertThat(service.loadUserByUsername("a@ufma.br").getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
    }
}
