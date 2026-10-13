package com.lab_programacao.sistema_monitoria.dto;

import com.lab_programacao.sistema_monitoria.entity.Turma;
import com.lab_programacao.sistema_monitoria.enums.*;

public record TurmaResponse(Long id, String titulo, String periodoLetivo, String fusoHorario, StatusTurma status, Long disciplinaId, Long professorResponsavelId) {
    public static TurmaResponse from(Turma u) { return new TurmaResponse(u.getId(), u.getTitulo(), u.getPeriodoLetivo(), u.getFusoHorario(), u.getStatus(), u.getDisciplina().getId(), u.getProfessorResponsavel().getId()); }
}
