package com.lab_programacao.sistema_monitoria.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ParticipacaoEmailRequest(
        @NotBlank @Email @Size(max = 255) String email) {}
