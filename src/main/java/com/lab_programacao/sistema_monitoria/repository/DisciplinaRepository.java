package com.lab_programacao.sistema_monitoria.repository;

import com.lab_programacao.sistema_monitoria.entity.Disciplina;
import com.lab_programacao.sistema_monitoria.enums.StatusParticipacao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface DisciplinaRepository extends JpaRepository<Disciplina, Long> {
    boolean existsByCodigo(String codigo);
}
