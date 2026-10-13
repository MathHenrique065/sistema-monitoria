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

class ServicesTest {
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
    @Test void cadastrarNormalizaEmail() {
        var u = usuarios.cadastrar(" Maria ", " MARIA@UFMA.BR ", "Senha-teste-123!");
        assertThat(u.getNome()).isEqualTo("Maria"); assertThat(u.getEmail()).isEqualTo("maria@ufma.br");
    }
    @Test void emailDuplicado() {
        when(ur.existsByEmail("maria@ufma.br")).thenReturn(true);
        assertThatThrownBy(() -> usuarios.cadastrar("Maria", " MARIA@UFMA.BR ", "Senha-teste-123!")).isInstanceOf(RegraNegocioException.class);
        verify(ur, never()).save(any());
    }
    @ParameterizedTest @NullAndEmptySource @ValueSource(strings = {" ", "invalido", "a@@ufma.br"})
    void emailInvalido(String email) { assertThatThrownBy(() -> usuarios.cadastrar("Maria", email, "Senha-teste-123!")).isInstanceOf(RegraNegocioException.class); }
    @Test void nomeObrigatorio() { assertThatThrownBy(() -> usuarios.cadastrar(" ", "m@ufma.br", "Senha-teste-123!")).isInstanceOf(RegraNegocioException.class); }
    @Test void disciplinaNormalizada() { assertThat(disciplinas.cadastrar(" Algoritmos ", " alg ").getCodigo()).isEqualTo("ALG"); }
    @Test void disciplinaDuplicada() {
        when(dr.existsByCodigo("ALG")).thenReturn(true);
        assertThatThrownBy(() -> disciplinas.cadastrar("Algoritmos", "alg")).isInstanceOf(RegraNegocioException.class);
    }
    @Test void disciplinaCamposObrigatorios() {
        assertThatThrownBy(() -> disciplinas.cadastrar(" ", "ALG")).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> disciplinas.cadastrar("Algoritmos", null)).isInstanceOf(RegraNegocioException.class);
    }
    @Test void criaTurmaEProfessor() {
        Turma criada = turmas.criar("Turma", "2026.2", "America/Fortaleza", 1L, 1L);
        assertThat(criada.getStatus()).isEqualTo(StatusTurma.EM_PREPARACAO);
        var captor = org.mockito.ArgumentCaptor.forClass(Participacao.class);
        verify(pr).save(captor.capture());
        assertThat(captor.getValue().getPapel()).isEqualTo(PapelTurma.PROFESSOR);
        assertThat(captor.getValue().getStatus()).isEqualTo(StatusParticipacao.ATIVA);
        assertThat(captor.getValue().getUsuario()).isSameAs(professor);
        assertThat(captor.getValue().getTurma()).isSameAs(criada);
    }
    @Test void referenciasAusentesImpedemCriacao() {
        assertThatThrownBy(() -> turmas.criar("T", "2026.2", "UTC", 99L, 1L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> turmas.criar("T", "2026.2", "UTC", 1L, 99L)).isInstanceOf(RecursoNaoEncontradoException.class);
        verify(tr, never()).save(any());
    }
    @Test void entradaTurmaInvalida() {
        assertThatThrownBy(() -> turmas.criar("T", "2026.2", "invalido", 1L, 1L)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> turmas.criar(" ", "2026.2", "UTC", 1L, 1L)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> turmas.criar("T", null, "UTC", 1L, 1L)).isInstanceOf(RegraNegocioException.class);
    }
    @Test void responsavelAtiva() { assertThat(turmas.ativar(10L, 1L).getStatus()).isEqualTo(StatusTurma.ATIVA); }
    @Test void monitorNaoAtivaNemVincula() {
        papel(PapelTurma.MONITOR);
        assertThatThrownBy(() -> turmas.ativar(10L, 2L)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> participacoes.vincularAluno(10L, 2L, 2L)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> participacoes.vincularMonitor(10L, 2L, 2L)).isInstanceOf(RegraNegocioException.class);
    }
    @Test void vinculaPreparacaoEAtiva() {
        assertThat(participacoes.vincularAluno(10L, 2L, 1L).getPapel()).isEqualTo(PapelTurma.ALUNO);
        turma.ativar();
        assertThat(participacoes.vincularMonitor(10L, 2L, 1L).getPapel()).isEqualTo(PapelTurma.MONITOR);
    }
    @Test void vinculoDuplicado() {
        when(pr.existsByUsuarioIdAndTurmaId(2L, 10L)).thenReturn(true);
        assertThatThrownBy(() -> participacoes.vincularAluno(10L, 2L, 1L)).isInstanceOf(RegraNegocioException.class);
        verify(pr, never()).save(any());
    }
    @Test void papeisDistintosEmTurmasDistintas() {
        var outra = id(new Turma("B", "2026.2", "UTC", StatusTurma.ATIVA, disciplina, professor), 20);
        when(tr.findById(20L)).thenReturn(Optional.of(outra));
        when(pr.findByUsuarioIdAndTurmaIdAndStatus(1L, 20L, StatusParticipacao.ATIVA))
            .thenReturn(Optional.of(new Participacao(PapelTurma.PROFESSOR, StatusParticipacao.ATIVA, professor, outra)));
        assertThat(participacoes.vincularAluno(10L, 2L, 1L).getPapel()).isEqualTo(PapelTurma.ALUNO);
        assertThat(participacoes.vincularMonitor(20L, 2L, 1L).getPapel()).isEqualTo(PapelTurma.MONITOR);
    }
    @Test void monitorAgendaPresencialEOnline() {
        turma.ativar(); papel(PapelTurma.MONITOR);
        var e = agendar(2L, inicio.plusSeconds(3600), ModalidadeEncontro.PRESENCIAL, "Sala 1", null);
        assertThat(e.getStatus()).isEqualTo(StatusEncontro.AGENDADO); assertThat(e.getCriador()).isSameAs(pessoa);
        assertThat(agendar(2L, inicio.plusSeconds(3600), ModalidadeEncontro.ONLINE, null, "https://aula.example").getLink()).isNotBlank();
    }
    @Test void professorAgenda() {
        turma.ativar(); assertThat(agendar(1L, inicio.plusSeconds(60), ModalidadeEncontro.PRESENCIAL, "Sala", null)).isNotNull();
    }
    @Test void alunoNaoAgenda() {
        turma.ativar(); papel(PapelTurma.ALUNO);
        assertThatThrownBy(() -> agendar(2L, inicio.plusSeconds(60), ModalidadeEncontro.PRESENCIAL, "Sala", null)).isInstanceOf(RegraNegocioException.class);
    }
    @Test void monitorDeOutraTurmaNaoAgenda() {
        turma.ativar();
        var outra = id(new Turma("B", "2026.2", "UTC", StatusTurma.ATIVA, disciplina, professor), 20);
        when(pr.findByUsuarioIdAndTurmaIdAndStatus(2L, 20L, StatusParticipacao.ATIVA))
            .thenReturn(Optional.of(new Participacao(PapelTurma.MONITOR, StatusParticipacao.ATIVA, pessoa, outra)));
        assertThatThrownBy(() -> agendar(2L, inicio.plusSeconds(60), ModalidadeEncontro.PRESENCIAL, "Sala", null)).isInstanceOf(RegraNegocioException.class);
    }
    @Test void preparacaoNaoAgenda() {
        assertThatThrownBy(() -> agendar(1L, inicio.plusSeconds(60), ModalidadeEncontro.PRESENCIAL, "Sala", null)).isInstanceOf(RegraNegocioException.class);
    }
    @Test void horarioLocalLinkEModalidadeObrigatorios() {
        turma.ativar();
        for (Instant fim : Arrays.asList(null, inicio, inicio.minusSeconds(1)))
            assertThatThrownBy(() -> agendar(1L, fim, ModalidadeEncontro.PRESENCIAL, "Sala", null)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> encontros.agendar(10L, 1L, "A", null, null, inicio, ModalidadeEncontro.PRESENCIAL, "Sala", null)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> agendar(1L, inicio.plusSeconds(60), ModalidadeEncontro.PRESENCIAL, " ", null)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> agendar(1L, inicio.plusSeconds(60), ModalidadeEncontro.ONLINE, null, null)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> agendar(1L, inicio.plusSeconds(60), null, null, null)).isInstanceOf(RegraNegocioException.class);
    }
    @Test void semVinculoNaoConsulta() {
        turma.ativar();
        var e = agendar(1L, inicio.plusSeconds(60), ModalidadeEncontro.PRESENCIAL, "Sala", null);
        when(er.findById(5L)).thenReturn(Optional.of(e));
        assertThatThrownBy(() -> encontros.buscarPorId(5L, 2L)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> encontros.listarPorTurma(10L, 2L)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> turmas.buscarPorId(10L, 2L)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> participacoes.listarPorTurma(10L, 2L)).isInstanceOf(RegraNegocioException.class);
    }
    @Test void preparacaoSoResponsavelConsulta() {
        papel(PapelTurma.ALUNO);
        assertThat(turmas.buscarPorId(10L, 1L)).isSameAs(turma);
        assertThatThrownBy(() -> turmas.buscarPorId(10L, 2L)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> participacoes.listarPorTurma(10L, 2L)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> encontros.listarPorTurma(10L, 2L)).isInstanceOf(RegraNegocioException.class);
    }
    @Test void listaSomenteTurmasAcessiveis() {
        when(pr.findByUsuarioIdAndStatus(2L, StatusParticipacao.ATIVA))
            .thenReturn(List.of(new Participacao(PapelTurma.ALUNO, StatusParticipacao.ATIVA, pessoa, turma)));
        assertThat(turmas.listarPorUsuario(2L)).isEmpty(); turma.ativar();
        assertThat(turmas.listarPorUsuario(2L)).containsExactly(turma);
    }
    @Test void alunoAtivoConsultaEncontros() {
        turma.ativar(); papel(PapelTurma.ALUNO);
        when(er.findByTurmaIdOrderByInicioAsc(10L)).thenReturn(List.of());
        assertThat(encontros.listarPorTurma(10L, 2L)).isEmpty();
        verify(er).findByTurmaIdOrderByInicioAsc(10L);
    }
    @Test void recursoAusenteNaoRetornaNull() {
        assertThatThrownBy(() -> usuarios.buscarPorId(99L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> disciplinas.buscarPorId(99L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> turmas.buscarPorId(99L, 1L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> encontros.buscarPorId(99L, 1L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

}
