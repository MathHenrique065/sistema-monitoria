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
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.dao.DataIntegrityViolationException;

@SpringBootTest
class TurmaTransacaoTest {
    @Autowired TurmaService service;
    @Autowired UsuarioRepository usuarios;
    @Autowired DisciplinaRepository disciplinas;
    @Autowired TurmaRepository turmas;
    @MockitoSpyBean ParticipacaoRepository participacoes;
    Usuario professor;
    Disciplina disciplina;
    @BeforeEach void setup() {
        professor = usuarios.saveAndFlush(new Usuario("Professor", UUID.randomUUID()+"@ufma.br"));
        professor.habilitarProfessor();
        professor = usuarios.saveAndFlush(professor);
        disciplina = disciplinas.saveAndFlush(new Disciplina("Algoritmos", UUID.randomUUID().toString()));
    }
    @Test void gravaTurmaEParticipacaoJuntas() {
        var turma = service.criar("A", "2026.2", "America/Fortaleza", disciplina.getId(), professor.getId());
        assertThat(turmas.existsById(turma.getId())).isTrue();
        assertThat(participacoes.findByTurmaId(turma.getId())).singleElement().satisfies(p -> {
            assertThat(p.getPapel()).isEqualTo(PapelTurma.PROFESSOR);
            assertThat(p.getStatus()).isEqualTo(StatusParticipacao.ATIVA);
        });
    }
    @Test void falhaNaParticipacaoDesfazTurma() {
        long antes = turmas.count();
        long vinculosAntes = participacoes.count();
        doAnswer(invocation -> {
            // Consulta dentro da transação prova que a primeira gravação ocorreu.
            assertThat(turmas.count()).isEqualTo(antes + 1);
            // Força erro real de NOT NULL no H2, durante a segunda gravação.
            Participacao p = invocation.getArgument(0);
            return participacoes.saveAndFlush(new Participacao(null, StatusParticipacao.ATIVA, p.getUsuario(), p.getTurma()));
        }).when(participacoes).save(any(Participacao.class));
        assertThatThrownBy(() -> service.criar("Falha", "2026.2", "UTC", disciplina.getId(), professor.getId()))
            .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(turmas.count()).isEqualTo(antes);
        assertThat(participacoes.count()).isEqualTo(vinculosAntes);
    }
}
