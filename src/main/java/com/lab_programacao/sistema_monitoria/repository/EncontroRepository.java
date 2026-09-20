package com.lab_programacao.sistema_monitoria.repository;

import com.lab_programacao.sistema_monitoria.entity.Encontro;
import com.lab_programacao.sistema_monitoria.enums.StatusParticipacao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface EncontroRepository extends JpaRepository<Encontro, Long> {
    List<Encontro> findByTurmaIdOrderByInicioAsc(Long turmaId);
}
