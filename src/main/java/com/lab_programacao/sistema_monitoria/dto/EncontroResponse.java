package com.lab_programacao.sistema_monitoria.dto;

import com.lab_programacao.sistema_monitoria.entity.Encontro;
import com.lab_programacao.sistema_monitoria.enums.ModalidadeEncontro;
import com.lab_programacao.sistema_monitoria.enums.StatusEncontro;
import java.time.Instant;

public record EncontroResponse(
        Long id,
        String titulo,
        String descricao,
        Instant inicio,
        Instant fim,
        ModalidadeEncontro modalidade,
        String local,
        String link,
        StatusEncontro status,
        Long turmaId,
        Long criadorId,
        String criadorNome) {
    public static EncontroResponse from(Encontro u) {
        return new EncontroResponse(
                u.getId(),
                u.getTitulo(),
                u.getDescricao(),
                u.getInicio(),
                u.getFim(),
                u.getModalidade(),
                u.getLocal(),
                u.getLink(),
                u.getStatus(),
                u.getTurma().getId(),
                u.getCriador().getId(),
                u.getCriador().getNome());
    }
}
