package com.lab_programacao.sistema_monitoria;

import com.lab_programacao.sistema_monitoria.entity.Usuario;
import com.lab_programacao.sistema_monitoria.exception.*;
import com.lab_programacao.sistema_monitoria.repository.UsuarioRepository;
import com.lab_programacao.sistema_monitoria.service.UsuarioService;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioServiceTest {
    private UsuarioRepository repository;
    private UsuarioService service;
    private ValidatorFactory factory;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    @BeforeEach void setup() {
        repository = mock(UsuarioRepository.class);
        factory = Validation.buildDefaultValidatorFactory();
        service = new UsuarioService(repository, factory.getValidator(), encoder);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
    }
    @AfterEach void fechar() { factory.close(); }

    @Test void cadastraComHashESemPrivilegios() {
        var a = service.cadastrar(" Maria ", " MARIA@UFMA.BR ", "senha-segura-123");
        var b = service.cadastrar("João", "joao@ufma.br", "senha-segura-123");
        assertThat(a.getNome()).isEqualTo("Maria");
        assertThat(a.getEmail()).isEqualTo("maria@ufma.br");
        assertThat(a.getSenhaHash()).isNotEqualTo("senha-segura-123").isNotEqualTo(b.getSenhaHash());
        assertThat(encoder.matches("senha-segura-123", a.getSenhaHash())).isTrue();
        assertThat(a.isProfessorHabilitado()).isFalse();
        assertThat(a.isAdministrador()).isFalse();
    }
    @ParameterizedTest @NullAndEmptySource @ValueSource(strings = {"curta", "            "})
    void rejeitaSenhaInvalida(String senha) {
        assertThatThrownBy(() -> service.cadastrar("A", "a@ufma.br", senha)).isInstanceOf(RegraNegocioException.class);
        verify(repository, never()).save(any());
    }
    @Test void limitaBytesUtf8SemTruncarSenha() {
        assertThatThrownBy(() -> service.cadastrar("A", "a@ufma.br", "á".repeat(37))).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.cadastrar("A", "a@ufma.br", "a".repeat(73))).isInstanceOf(RegraNegocioException.class);
        assertThat(service.cadastrar("A", "a@ufma.br", "á".repeat(36))).isNotNull();
    }
    @Test void duplicidadeNormalizadaGeraConflito() {
        when(repository.existsByEmail("a@ufma.br")).thenReturn(true);
        assertThatThrownBy(() -> service.cadastrar("A", " A@UFMA.BR ", "senha-segura-123")).isInstanceOf(ConflitoException.class);
        verify(repository, never()).save(any());
    }
    @Test void contaComumNaoEProfessor() {
        when(repository.findById(1L)).thenReturn(Optional.of(new Usuario("A", "a@ufma.br")));
        assertThatThrownBy(() -> service.exigirProfessorHabilitado(1L)).isInstanceOf(AcessoNegadoException.class);
    }
    @Test void habilitaContaSemConcederAdmin() {
        var u = new Usuario("A", "a@ufma.br");
        when(repository.findById(1L)).thenReturn(Optional.of(u));
        assertThat(service.habilitarProfessor(1L).isProfessorHabilitado()).isTrue();
        assertThat(u.isAdministrador()).isFalse();
        assertThat(service.exigirProfessorHabilitado(1L)).isSameAs(u);
    }
    @ParameterizedTest @NullSource @ValueSource(longs = {0, -1})
    void idInvalido(Long id) {
        assertThatThrownBy(() -> service.buscarPorId(id)).isInstanceOf(RegraNegocioException.class);
        verify(repository, never()).findById(any());
    }
}
