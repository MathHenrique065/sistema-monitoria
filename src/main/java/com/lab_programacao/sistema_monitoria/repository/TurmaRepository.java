package com.lab_programacao.sistema_monitoria.repository;

import com.lab_programacao.sistema_monitoria.entity.Turma;
import com.lab_programacao.sistema_monitoria.enums.StatusParticipacao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface TurmaRepository extends JpaRepository<Turma, Long> {
    
}
