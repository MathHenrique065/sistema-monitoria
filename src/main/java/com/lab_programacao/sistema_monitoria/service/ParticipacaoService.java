package com.lab_programacao.sistema_monitoria.service;

import com.lab_programacao.sistema_monitoria.dto.ParticipacaoResponse;
import com.lab_programacao.sistema_monitoria.entity.Participacao;
import com.lab_programacao.sistema_monitoria.entity.Turma;
import com.lab_programacao.sistema_monitoria.entity.Usuario;
import com.lab_programacao.sistema_monitoria.enums.PapelTurma;
import com.lab_programacao.sistema_monitoria.enums.StatusParticipacao;
import com.lab_programacao.sistema_monitoria.exception.ConflitoException;
import com.lab_programacao.sistema_monitoria.repository.ParticipacaoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Transactional
    public Participacao vincularAlunoPorEmail(Long turmaId, String email, Long executorId) {
        return vincularPorEmail(turmaId, email, executorId, PapelTurma.ALUNO);
    }

    @Transactional
    public Participacao vincularMonitorPorEmail(Long turmaId, String email, Long executorId) {
        return vincularPorEmail(turmaId, email, executorId, PapelTurma.MONITOR);
    }

    private Participacao vincularPorEmail(Long turmaId, String email, Long executorId, PapelTurma papel) {
        Turma turma = acesso.exigirResponsavel(turmaId, executorId);
        Usuario usuario = usuarios.buscarPorEmail(email);
        if (repository.existsByUsuarioIdAndTurmaId(usuario.getId(), turmaId)) {
            throw new ConflitoException("Usuário já vinculado à turma");
        }
        Participacao salva = repository.save(new Participacao(papel, StatusParticipacao.ATIVA, usuario, turma));
        salva.getUsuario().getNome();
        return salva;
    }

    private Participacao vincular(Long turmaId, Long usuarioId, Long executorId, PapelTurma papel) {
        Turma turma = acesso.exigirResponsavel(turmaId, executorId);
        Usuario usuario = usuarios.buscarPorId(usuarioId);
        if (repository.existsByUsuarioIdAndTurmaId(usuarioId, turmaId)) {
            throw new ConflitoException("Usuário já vinculado à turma");
        }
        Participacao salva = repository.save(new Participacao(papel, StatusParticipacao.ATIVA, usuario, turma));
        salva.getUsuario().getNome();
        return salva;
    }

    @Transactional(readOnly = true)
    public List<Participacao> listarPorTurma(Long turmaId, Long executorId) {
        acesso.exigirConsulta(turmaId, executorId);
        List<Participacao> lista = repository.findByTurmaId(turmaId);
        lista.forEach(p -> p.getUsuario().getNome());
        return lista;
    }

    @Transactional(readOnly = true)
    public List<ParticipacaoResponse> listarRespostasPorTurma(Long turmaId, Long executorId) {
        Turma turma = acesso.exigirConsulta(turmaId, executorId);
        boolean incluirEmail = turma.getProfessorResponsavel().getId().equals(executorId);
        return repository.findByTurmaId(turmaId).stream()
                .map(p -> ParticipacaoResponse.from(p, incluirEmail))
                .toList();
    }
}
