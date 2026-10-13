package com.lab_programacao.sistema_monitoria.dto;

import com.lab_programacao.sistema_monitoria.entity.Usuario;
import com.lab_programacao.sistema_monitoria.enums.*;

public record UsuarioResponse(Long id, String nome, String email, boolean professorHabilitado) {
    public static UsuarioResponse from(Usuario u) { return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.isProfessorHabilitado()); }
}
