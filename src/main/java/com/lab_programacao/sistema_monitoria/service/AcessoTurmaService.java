package com.lab_programacao.sistema_monitoria.service;

import com.lab_programacao.sistema_monitoria.entity.*;
import com.lab_programacao.sistema_monitoria.enums.*;
import com.lab_programacao.sistema_monitoria.exception.*;
import com.lab_programacao.sistema_monitoria.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.time.*;

@Service
public class AcessoTurmaService {
    private final TurmaRepository turmas;
    private final ParticipacaoRepository participacoes;

    public AcessoTurmaService(TurmaRepository turmas, ParticipacaoRepository participacoes) {
        this.turmas = turmas;
        this.participacoes = participacoes;
    }

    @Transactional(readOnly = true)
    public Turma exigirResponsavel(Long turmaId, Long executorId) {
        Turma turma = obter(turmaId);
        Participacao participacao = exigirParticipante(turma, executorId);
        if (!turma.getProfessorResponsavel().getId().equals(executorId)
                || participacao.getPapel() != PapelTurma.PROFESSOR) {
            throw new RegraNegocioException("Ação permitida apenas ao professor responsável");
        }
        return turma;
    }
    @Transactional(readOnly = true)
    public Turma exigirConsulta(Long turmaId, Long executorId) {
        Turma turma = obter(turmaId);
        exigirParticipante(turma, executorId);
        if (turma.getStatus() == StatusTurma.EM_PREPARACAO
                && !turma.getProfessorResponsavel().getId().equals(executorId)) {
            throw new RegraNegocioException("Turma em preparação é acessível apenas ao responsável");
        }
        return turma;
    }
    @Transactional(readOnly = true)
    public Participacao exigirParticipante(Turma turma, Long executorId) {
        return participacoes.findByUsuarioIdAndTurmaIdAndStatus(Validacao.id(executorId), turma.getId(), StatusParticipacao.ATIVA)
                .orElseThrow(() -> new RegraNegocioException("Usuário não é participante ativo desta turma"));
    }
    private Turma obter(Long id) {
        return turmas.findById(Validacao.id(id)).orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada"));
    }

}
