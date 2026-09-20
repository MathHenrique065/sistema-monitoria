package com.lab_programacao.sistema_monitoria.repository;

import com.lab_programacao.sistema_monitoria.entity.Participacao;
import com.lab_programacao.sistema_monitoria.enums.StatusParticipacao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface ParticipacaoRepository extends JpaRepository<Participacao, Long> {
    boolean existsByUsuarioIdAndTurmaId(Long usuarioId, Long turmaId);
    Optional<Participacao> findByUsuarioIdAndTurmaIdAndStatus(Long usuarioId, Long turmaId, StatusParticipacao status);
    List<Participacao> findByTurmaId(Long turmaId);
    List<Participacao> findByUsuarioIdAndStatus(Long usuarioId, StatusParticipacao status);
}
