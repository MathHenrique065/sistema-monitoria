package com.lab_programacao.sistema_monitoria.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.lab_programacao.sistema_monitoria.entity.Participacao;
import com.lab_programacao.sistema_monitoria.enums.PapelTurma;
import com.lab_programacao.sistema_monitoria.enums.StatusParticipacao;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ParticipacaoResponse(
        Long id,
        PapelTurma papel,
        StatusParticipacao status,
        Long usuarioId,
        String usuarioNome,
        String usuarioEmail,
        Long turmaId) {
    public static ParticipacaoResponse from(Participacao u) {
        return from(u, false);
    }

    public static ParticipacaoResponse from(Participacao u, boolean incluirEmail) {
        return new ParticipacaoResponse(
                u.getId(),
                u.getPapel(),
                u.getStatus(),
                u.getUsuario().getId(),
                u.getUsuario().getNome(),
                incluirEmail ? u.getUsuario().getEmail() : null,
                u.getTurma().getId());
    }
}
