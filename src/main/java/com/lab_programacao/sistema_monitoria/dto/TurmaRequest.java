package com.lab_programacao.sistema_monitoria.dto;

import jakarta.validation.constraints.*;

public record TurmaRequest(@NotBlank @Size(max = 255) String titulo,
    @NotBlank @Size(max = 255) String periodoLetivo,
    @NotBlank @Size(max = 255) String fusoHorario,
    @NotNull @Positive Long disciplinaId) {}
