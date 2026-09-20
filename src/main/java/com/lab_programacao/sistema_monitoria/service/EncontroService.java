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
public class EncontroService {
    private final EncontroRepository repository;
    private final AcessoTurmaService acesso;

    public EncontroService(EncontroRepository repository, AcessoTurmaService acesso) {
        this.repository = repository;
        this.acesso = acesso;
    }

    @Transactional
    public Encontro agendar(Long turmaId, Long executorId, String titulo, String descricao,
                            Instant inicio, Instant fim, ModalidadeEncontro modalidade, String local, String link) {
        Turma turma = acesso.exigirConsulta(turmaId, executorId);
        if (turma.getStatus() != StatusTurma.ATIVA) throw new RegraNegocioException("Turma deve estar ativa");
        Participacao autor = acesso.exigirParticipante(turma, executorId);
        if (autor.getPapel() != PapelTurma.PROFESSOR && autor.getPapel() != PapelTurma.MONITOR)
            throw new RegraNegocioException("Apenas professor ou monitor da turma pode agendar");
        titulo = Validacao.texto(titulo, "Título");
        if (inicio == null || fim == null || !inicio.isBefore(fim)) throw new RegraNegocioException("Início deve ser anterior ao fim");
        if (modalidade == null) throw new RegraNegocioException("Modalidade é obrigatória");
        if (descricao != null && descricao.length() > 4000) throw new RegraNegocioException("Descrição deve ter até 4000 caracteres");
        if (modalidade == ModalidadeEncontro.PRESENCIAL) { local = Validacao.texto(local, "Local"); link = null; }
        else { link = Validacao.texto(link, "Link"); local = null; }
        return repository.save(new Encontro(titulo, descricao, inicio, fim, modalidade, local, link,
                StatusEncontro.AGENDADO, turma, autor.getUsuario()));
    }
    @Transactional(readOnly = true)
    public Encontro buscarPorId(Long id, Long executorId) {
        Encontro encontro = repository.findById(Validacao.id(id)).orElseThrow(() -> new RecursoNaoEncontradoException("Encontro não encontrado"));
        acesso.exigirConsulta(encontro.getTurma().getId(), executorId);
        return encontro;
    }
    @Transactional(readOnly = true)
    public List<Encontro> listarPorTurma(Long turmaId, Long executorId) {
        acesso.exigirConsulta(turmaId, executorId);
        return repository.findByTurmaIdOrderByInicioAsc(turmaId);
    }

}
