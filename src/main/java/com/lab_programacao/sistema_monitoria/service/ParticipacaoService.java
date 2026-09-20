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
public class ParticipacaoService {
    private final ParticipacaoRepository repository;
    private final UsuarioService usuarios;
    private final AcessoTurmaService acesso;

    public ParticipacaoService(ParticipacaoRepository repository, UsuarioService usuarios, AcessoTurmaService acesso) {
        this.repository = repository;
        this.usuarios = usuarios;
        this.acesso = acesso;
    }

    @Transactional
    public Participacao vincularAluno(Long turmaId, Long usuarioId, Long executorId) {
        return vincular(turmaId, usuarioId, executorId, PapelTurma.ALUNO);
    }
    @Transactional
    public Participacao vincularMonitor(Long turmaId, Long usuarioId, Long executorId) {
        return vincular(turmaId, usuarioId, executorId, PapelTurma.MONITOR);
    }
    private Participacao vincular(Long turmaId, Long usuarioId, Long executorId, PapelTurma papel) {
        Turma turma = acesso.exigirResponsavel(turmaId, executorId);
        Usuario usuario = usuarios.buscarPorId(usuarioId);
        if (repository.existsByUsuarioIdAndTurmaId(usuarioId, turmaId)) throw new RegraNegocioException("Usuário já vinculado à turma");
        return repository.save(new Participacao(papel, StatusParticipacao.ATIVA, usuario, turma));
    }
    @Transactional(readOnly = true)
    public List<Participacao> listarPorTurma(Long turmaId, Long executorId) {
        acesso.exigirConsulta(turmaId, executorId);
        return repository.findByTurmaId(turmaId);
    }

}
