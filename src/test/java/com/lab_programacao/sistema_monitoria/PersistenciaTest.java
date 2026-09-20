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

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import jakarta.persistence.EntityManager;

@DataJpaTest
class PersistenciaTest {
    @Autowired UsuarioRepository usuarios;
    @Autowired DisciplinaRepository disciplinas;
    @Autowired TurmaRepository turmas;
    @Autowired ParticipacaoRepository participacoes;
    @Autowired EncontroRepository encontros;
    @Autowired EntityManager em;
    Usuario professor;
    Disciplina disciplina;
    Turma turma;
    @BeforeEach void setup() {
        professor = usuarios.saveAndFlush(new Usuario("Professor", "prof@ufma.br"));
        disciplina = disciplinas.saveAndFlush(new Disciplina("Algoritmos", "ALG"));
        turma = turmas.saveAndFlush(new Turma("A", "2026.2", "America/Fortaleza", StatusTurma.ATIVA, disciplina, professor));
    }
    private Encontro encontro(Turma t, Instant inicio) {
        return new Encontro("Revisão", "Descrição", inicio, inicio.plusSeconds(60), ModalidadeEncontro.PRESENCIAL, "Sala", null, StatusEncontro.AGENDADO, t, professor);
    }
    @Test void recuperaTodosOsVinculosEEnums() {
        var p = participacoes.saveAndFlush(new Participacao(PapelTurma.PROFESSOR, StatusParticipacao.ATIVA, professor, turma));
        var e = encontros.saveAndFlush(encontro(turma, Instant.parse("2026-10-01T12:00:00Z")));
        em.clear();
        var salvo = encontros.findById(e.getId()).orElseThrow();
        assertThat(salvo.getTurma().getDisciplina().getCodigo()).isEqualTo("ALG");
        assertThat(salvo.getTurma().getProfessorResponsavel().getEmail()).isEqualTo("prof@ufma.br");
        assertThat(salvo.getCriador().getId()).isEqualTo(professor.getId());
        assertThat(salvo.getInicio()).isEqualTo(e.getInicio());
        assertThat(salvo.getStatus()).isEqualTo(StatusEncontro.AGENDADO);
        assertThat(salvo.getTurma().getFusoHorario()).isEqualTo("America/Fortaleza");
        assertThat(participacoes.findById(p.getId()).orElseThrow().getPapel()).isEqualTo(PapelTurma.PROFESSOR);
        assertThat(em.createNativeQuery("select papel from participacao where id = :id").setParameter("id", p.getId()).getSingleResult()).isEqualTo("PROFESSOR");
    }
    @Test void emailUnico() {
        assertThatThrownBy(() -> usuarios.saveAndFlush(new Usuario("Outro", "prof@ufma.br"))).isInstanceOf(DataIntegrityViolationException.class);
    }
    @Test void codigoUnico() {
        assertThatThrownBy(() -> disciplinas.saveAndFlush(new Disciplina("Outra", "ALG"))).isInstanceOf(DataIntegrityViolationException.class);
    }
    @Test void participacaoUnica() {
        participacoes.saveAndFlush(new Participacao(PapelTurma.ALUNO, StatusParticipacao.ATIVA, professor, turma));
        assertThatThrownBy(() -> participacoes.saveAndFlush(new Participacao(PapelTurma.MONITOR, StatusParticipacao.ATIVA, professor, turma))).isInstanceOf(DataIntegrityViolationException.class);
    }
    @Test void consultasNaoMisturamTurmasEOrdenamEncontros() {
        var outra = turmas.saveAndFlush(new Turma("B", "2026.2", "UTC", StatusTurma.ATIVA, disciplina, professor));
        var p1 = participacoes.saveAndFlush(new Participacao(PapelTurma.PROFESSOR, StatusParticipacao.ATIVA, professor, turma));
        participacoes.saveAndFlush(new Participacao(PapelTurma.MONITOR, StatusParticipacao.ATIVA, professor, outra));
        var tarde = encontros.saveAndFlush(encontro(turma, Instant.parse("2026-10-01T14:00:00Z")));
        var cedo = encontros.saveAndFlush(encontro(turma, Instant.parse("2026-10-01T12:00:00Z")));
        encontros.saveAndFlush(encontro(outra, Instant.parse("2026-10-01T13:00:00Z")));
        em.clear();
        assertThat(participacoes.findByTurmaId(turma.getId())).extracting(Participacao::getId).containsExactly(p1.getId());
        assertThat(encontros.findByTurmaIdOrderByInicioAsc(turma.getId())).extracting(Encontro::getId).containsExactly(cedo.getId(), tarde.getId());
        assertThat(participacoes.findByUsuarioIdAndTurmaIdAndStatus(professor.getId(), outra.getId(), StatusParticipacao.ATIVA)).get().extracting(Participacao::getPapel).isEqualTo(PapelTurma.MONITOR);
    }
}
