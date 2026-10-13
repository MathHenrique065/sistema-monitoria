package com.lab_programacao.sistema_monitoria.dto;

import jakarta.validation.constraints.*;

public record UsuarioRequest(@NotBlank @Size(max = 255) String nome,
    @NotBlank @Email @Size(max = 255) String email,
    @NotBlank @Size(min = 12, max = 72) String senha) {}
