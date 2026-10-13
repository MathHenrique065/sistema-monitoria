package com.lab_programacao.sistema_monitoria;

import com.lab_programacao.sistema_monitoria.entity.Usuario;
import com.lab_programacao.sistema_monitoria.repository.UsuarioRepository;
import com.lab_programacao.sistema_monitoria.service.UsuarioService;
import com.lab_programacao.sistema_monitoria.security.AdminBootstrap;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminBootstrapTest {
    final UsuarioRepository repository = mock(UsuarioRepository.class);
    final UsuarioService usuarios = mock(UsuarioService.class);
    @Test void criaAdminExplicitamenteSemProfessorAutomatico() {
        var u = new Usuario("Administrador", "a@ufma.br");
        when(usuarios.cadastrar("Administrador", "a@ufma.br", "senha-segura-123")).thenReturn(u);
        new AdminBootstrap(repository, usuarios, "a@ufma.br", "senha-segura-123").run(null);
        assertThat(u.isAdministrador()).isTrue();
        assertThat(u.isProfessorHabilitado()).isFalse();
        verify(repository).save(u);
    }
    @Test void naoPromoveContaExistentePublica() {
        when(repository.findByEmail("a@ufma.br")).thenReturn(Optional.of(new Usuario("Pessoa", "a@ufma.br")));
        assertThatThrownBy(() -> new AdminBootstrap(repository, usuarios, " A@UFMA.BR ", "senha").run(null))
            .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(usuarios);
        verify(repository, never()).save(any());
    }
    @Test void bootstrapRepetidoNaoRedefineSenha() {
        var u = new Usuario("Admin", "a@ufma.br"); u.habilitarAdministrador();
        when(repository.findByEmail("a@ufma.br")).thenReturn(Optional.of(u));
        new AdminBootstrap(repository, usuarios, "a@ufma.br", "outra").run(null);
        verifyNoInteractions(usuarios);
        verify(repository, never()).save(any());
    }
}
