package com.lab_programacao.sistema_monitoria;
import com.lab_programacao.sistema_monitoria.entity.*;
import com.lab_programacao.sistema_monitoria.enums.*;
import com.lab_programacao.sistema_monitoria.exception.*;
import com.lab_programacao.sistema_monitoria.repository.*;
import com.lab_programacao.sistema_monitoria.service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import java.time.Instant;
import java.util.*;

class RegrasServicosTest {
    UsuarioRepository ur;
    DisciplinaRepository dr;
    TurmaRepository tr;
    ParticipacaoRepository pr;
    EncontroRepository er;
    UsuarioService usuarios;
    DisciplinaService disciplinas;
    TurmaService turmas;
    ParticipacaoService participacoes;
    EncontroService encontros;
    jakarta.validation.ValidatorFactory factory;
    Usuario professor, pessoa;
    Disciplina disciplina;
    Turma turma;
    final Instant inicio = Instant.parse("2026-10-01T12:00:00Z");

    private <T> T id(T objeto, long id) {
        org.springframework.test.util.ReflectionTestUtils.setField(objeto, "id", id);
        return objeto;
    }
    @BeforeEach void setup() {
        ur = mock(UsuarioRepository.class); dr = mock(DisciplinaRepository.class);
        tr = mock(TurmaRepository.class); pr = mock(ParticipacaoRepository.class); er = mock(EncontroRepository.class);
        factory = jakarta.validation.Validation.buildDefaultValidatorFactory();
        usuarios = new UsuarioService(ur, factory.getValidator(), new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4)); disciplinas = new DisciplinaService(dr);
        var acesso = new AcessoTurmaService(tr, pr);
        turmas = new TurmaService(tr, pr, usuarios, disciplinas, acesso);
        participacoes = new ParticipacaoService(pr, usuarios, acesso); encontros = new EncontroService(er, acesso);
        professor = id(new Usuario("Professor", "prof@ufma.br"), 1);
        professor.habilitarProfessor();
        pessoa = id(new Usuario("Pessoa", "pessoa@ufma.br"), 2);
        disciplina = id(new Disciplina("Programação", "PROG"), 1);
        turma = id(new Turma("Turma A", "2026.2", "America/Fortaleza", StatusTurma.EM_PREPARACAO, disciplina, professor), 10);
        when(ur.findById(1L)).thenReturn(Optional.of(professor));
        when(ur.findById(2L)).thenReturn(Optional.of(pessoa));
        when(dr.findById(1L)).thenReturn(Optional.of(disciplina));
        when(tr.findById(10L)).thenReturn(Optional.of(turma));
        when(pr.findByUsuarioIdAndTurmaIdAndStatus(1L, 10L, StatusParticipacao.ATIVA))
            .thenReturn(Optional.of(new Participacao(PapelTurma.PROFESSOR, StatusParticipacao.ATIVA, professor, turma)));
        when(ur.save(any())).thenAnswer(i -> i.getArgument(0));
        when(dr.save(any())).thenAnswer(i -> i.getArgument(0));
        when(tr.save(any())).thenAnswer(i -> id(i.getArgument(0), 10));
        when(pr.save(any())).thenAnswer(i -> i.getArgument(0));
        when(er.save(any())).thenAnswer(i -> i.getArgument(0));
    }
    @AfterEach void fechar() { factory.close(); }
    private void papel(PapelTurma papel) {
        when(pr.findByUsuarioIdAndTurmaIdAndStatus(2L, 10L, StatusParticipacao.ATIVA))
            .thenReturn(Optional.of(new Participacao(papel, StatusParticipacao.ATIVA, pessoa, turma)));
    }
    private Encontro agendar(Long autor, Instant fim, ModalidadeEncontro modalidade, String local, String link) {
        return encontros.agendar(10L, autor, "Revisão", "Exercícios", inicio, fim, modalidade, local, link);
    }
    @Test void contaSemHabilitacaoNaoCriaTurma() {
        assertThatThrownBy(() -> turmas.criar("T", "2026.2", "UTC", 1L, 2L)).isInstanceOf(AcessoNegadoException.class);
        verify(tr, never()).save(any());
        verify(pr, never()).save(any());
    }
    @Test void ativacaoRepetidaGeraConflito() {
        turma.ativar();
        assertThatThrownBy(() -> turmas.ativar(10L, 1L)).isInstanceOf(ConflitoException.class);
    }
    @ParameterizedTest @ValueSource(strings = {"javascript:alert(1)", "ftp://site.example", "sem-url", "https://", "https://user:senha@site.example"})
    void rejeitaLinkNaoHttpOuComCredenciais(String link) {
        turma.ativar();
        assertThatThrownBy(() -> agendar(1L, inicio.plusSeconds(60), ModalidadeEncontro.ONLINE, null, link))
            .isInstanceOf(RegraNegocioException.class);
        verify(er, never()).save(any());
    }
    @Test void removeCampoDaOutraModalidade() {
        turma.ativar();
        assertThat(agendar(1L, inicio.plusSeconds(60), ModalidadeEncontro.ONLINE, "Sala", "https://site.example").getLocal()).isNull();
        assertThat(agendar(1L, inicio.plusSeconds(60), ModalidadeEncontro.PRESENCIAL, "Sala", "https://site.example").getLink()).isNull();
    }
    @Test void descricaoLongaNaoPersiste() {
        turma.ativar();
        assertThatThrownBy(() -> encontros.agendar(10L, 1L, "T", "x".repeat(4001), inicio,
            inicio.plusSeconds(60), ModalidadeEncontro.PRESENCIAL, "Sala", null)).isInstanceOf(RegraNegocioException.class);
        verify(er, never()).save(any());
    }
    @Test void listaDisciplinasEParticipacoes() {
        when(dr.findAll()).thenReturn(List.of(disciplina));
        assertThat(disciplinas.listar()).containsExactly(disciplina);
        var vinculo = new Participacao(PapelTurma.ALUNO, StatusParticipacao.ATIVA, pessoa, turma);
        when(pr.findByTurmaId(10L)).thenReturn(List.of(vinculo));
        assertThat(participacoes.listarPorTurma(10L, 1L)).containsExactly(vinculo);
    }
    @Test void usuarioAusenteNaoVincula() {
        assertThatThrownBy(() -> participacoes.vincularMonitor(10L, 99L, 1L)).isInstanceOf(RecursoNaoEncontradoException.class);
        verify(pr, never()).save(any());
    }
    @Test void consultaEncontroPorIdRespeitaVinculo() {
        turma.ativar(); papel(PapelTurma.ALUNO);
        var e = agendar(1L, inicio.plusSeconds(60), ModalidadeEncontro.PRESENCIAL, "Sala", null);
        when(er.findById(5L)).thenReturn(Optional.of(e));
        assertThat(encontros.buscarPorId(5L, 2L)).isSameAs(e);
    }
}
