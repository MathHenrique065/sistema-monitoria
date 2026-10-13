package com.lab_programacao.sistema_monitoria.dto;

import com.lab_programacao.sistema_monitoria.entity.Participacao;
import com.lab_programacao.sistema_monitoria.enums.*;

public record ParticipacaoResponse(Long id, PapelTurma papel, StatusParticipacao status, Long usuarioId, Long turmaId) {
    public static ParticipacaoResponse from(Participacao u) { return new ParticipacaoResponse(u.getId(), u.getPapel(), u.getStatus(), u.getUsuario().getId(), u.getTurma().getId()); }
}
