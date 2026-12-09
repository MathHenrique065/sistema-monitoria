package com.lab_programacao.sistema_monitoria.dto;

import com.lab_programacao.sistema_monitoria.entity.Usuario;

public record PerfilResponse(
        Long id,
        String nome,
        String email,
        boolean professorHabilitado,
        boolean administrador) {
    public static PerfilResponse from(Usuario u) {
        return new PerfilResponse(
                u.getId(),
                u.getNome(),
                u.getEmail(),
                u.isProfessorHabilitado(),
                u.isAdministrador());
    }
}
