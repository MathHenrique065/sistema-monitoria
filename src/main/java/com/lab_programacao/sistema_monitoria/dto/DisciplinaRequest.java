package com.lab_programacao.sistema_monitoria.dto;

import jakarta.validation.constraints.*;

public record DisciplinaRequest(@NotBlank @Size(max = 255) String nome, @NotBlank @Size(max = 255) String codigo) {}
