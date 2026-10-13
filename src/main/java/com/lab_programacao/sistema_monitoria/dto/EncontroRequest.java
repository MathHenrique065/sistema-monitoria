package com.lab_programacao.sistema_monitoria.dto;

import jakarta.validation.constraints.*;

public record EncontroRequest(@NotBlank @Size(max = 255) String titulo,
    @Size(max = 4000) String descricao,
    @NotNull java.time.Instant inicio, @NotNull java.time.Instant fim,
    @NotNull com.lab_programacao.sistema_monitoria.enums.ModalidadeEncontro modalidade,
    @Size(max = 255) String local, @Size(max = 255) String link) {}
