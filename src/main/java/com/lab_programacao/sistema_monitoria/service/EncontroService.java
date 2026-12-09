package com.lab_programacao.sistema_monitoria.service;

import com.lab_programacao.sistema_monitoria.entity.Encontro;
import com.lab_programacao.sistema_monitoria.entity.Participacao;
import com.lab_programacao.sistema_monitoria.entity.Turma;
import com.lab_programacao.sistema_monitoria.enums.ModalidadeEncontro;
import com.lab_programacao.sistema_monitoria.enums.PapelTurma;
import com.lab_programacao.sistema_monitoria.enums.StatusEncontro;
import com.lab_programacao.sistema_monitoria.enums.StatusTurma;
import com.lab_programacao.sistema_monitoria.exception.AcessoNegadoException;
import com.lab_programacao.sistema_monitoria.exception.RecursoNaoEncontradoException;
import com.lab_programacao.sistema_monitoria.exception.RegraNegocioException;
import com.lab_programacao.sistema_monitoria.repository.EncontroRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
            throw new AcessoNegadoException("Apenas professor ou monitor da turma pode agendar");
        titulo = Validacao.texto(titulo, "Título");
        if (inicio == null || fim == null || !inicio.isBefore(fim)) throw new RegraNegocioException("Início deve ser anterior ao fim");
        if (modalidade == null) throw new RegraNegocioException("Modalidade é obrigatória");
        if (descricao != null && descricao.length() > 4000) throw new RegraNegocioException("Descrição deve ter até 4000 caracteres");
        if (modalidade == ModalidadeEncontro.PRESENCIAL) { local = Validacao.texto(local, "Local"); link = null; }
        else { link = Validacao.link(link); local = null; }
        Encontro salvo = repository.save(new Encontro(titulo, descricao, inicio, fim, modalidade, local, link,
                StatusEncontro.AGENDADO, turma, autor.getUsuario()));
        salvo.getCriador().getNome();
        return salvo;
    }

    @Transactional(readOnly = true)
    public Encontro buscarPorId(Long id, Long executorId) {
        Encontro encontro = repository.findById(Validacao.id(id))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Encontro não encontrado"));
        acesso.exigirConsulta(encontro.getTurma().getId(), executorId);
        encontro.getCriador().getNome();
        return encontro;
    }

    @Transactional(readOnly = true)
    public List<Encontro> listarPorTurma(Long turmaId, Long executorId) {
        acesso.exigirConsulta(turmaId, executorId);
        List<Encontro> lista = repository.findByTurmaIdOrderByInicioAsc(turmaId);
        lista.forEach(e -> e.getCriador().getNome());
        return lista;
    }
}
