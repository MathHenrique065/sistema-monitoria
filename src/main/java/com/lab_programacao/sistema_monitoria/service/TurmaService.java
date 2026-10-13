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
public class TurmaService {
    private final TurmaRepository repository;
    private final ParticipacaoRepository participacoes;
    private final UsuarioService usuarios;
    private final DisciplinaService disciplinas;
    private final AcessoTurmaService acesso;

    public TurmaService(TurmaRepository repository, ParticipacaoRepository participacoes, UsuarioService usuarios, DisciplinaService disciplinas, AcessoTurmaService acesso) {
        this.repository = repository;
        this.participacoes = participacoes;
        this.usuarios = usuarios;
        this.disciplinas = disciplinas;
        this.acesso = acesso;
    }

    @Transactional
    public Turma criar(String titulo, String periodoLetivo, String fusoHorario, Long disciplinaId, Long responsavelId) {
        titulo = Validacao.texto(titulo, "Título");
        periodoLetivo = Validacao.texto(periodoLetivo, "Período letivo");
        fusoHorario = Validacao.texto(fusoHorario, "Fuso horário");
        try { ZoneId.of(fusoHorario); }
        catch (DateTimeException e) { throw new RegraNegocioException("Fuso horário inválido"); }
        Disciplina disciplina = disciplinas.buscarPorId(disciplinaId);
        Usuario professor = usuarios.exigirProfessorHabilitado(responsavelId);
        Turma turma = repository.save(new Turma(titulo, periodoLetivo, fusoHorario, StatusTurma.EM_PREPARACAO, disciplina, professor));
        participacoes.save(new Participacao(PapelTurma.PROFESSOR, StatusParticipacao.ATIVA, professor, turma));
        return turma;
    }
    @Transactional(readOnly = true)
    public Turma buscarPorId(Long id, Long executorId) { return acesso.exigirConsulta(id, executorId); }

    @Transactional(readOnly = true)
    public List<Turma> listarPorUsuario(Long executorId) {
        usuarios.buscarPorId(executorId);
        return participacoes.findByUsuarioIdAndStatus(executorId, StatusParticipacao.ATIVA).stream()
                .map(Participacao::getTurma)
                .filter(t -> t.getStatus() == StatusTurma.ATIVA || t.getProfessorResponsavel().getId().equals(executorId))
                .toList();
    }
    @Transactional
    public Turma ativar(Long id, Long executorId) {
        Turma turma = acesso.exigirResponsavel(id, executorId);
        if (turma.getStatus() != StatusTurma.EM_PREPARACAO)
            throw new ConflitoException("A turma já está ativa");
        turma.ativar();
        return repository.save(turma);
    }

}
