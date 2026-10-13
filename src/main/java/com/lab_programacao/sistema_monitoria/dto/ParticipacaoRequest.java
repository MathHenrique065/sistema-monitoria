package com.lab_programacao.sistema_monitoria.dto;

import jakarta.validation.constraints.*;

public record ParticipacaoRequest(@NotNull @Positive Long usuarioId) {}
