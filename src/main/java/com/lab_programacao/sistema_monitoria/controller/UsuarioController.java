package com.lab_programacao.sistema_monitoria.controller;

import com.lab_programacao.sistema_monitoria.dto.*;
import com.lab_programacao.sistema_monitoria.security.UsuarioAutenticado;
import com.lab_programacao.sistema_monitoria.service.*;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final UsuarioService usuarios;
    public UsuarioController(UsuarioService usuarios) { this.usuarios = usuarios; }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UsuarioResponse> listar() {
        return usuarios.listar().stream().map(UsuarioResponse::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == principal.id")
    public UsuarioResponse buscar(@PathVariable Long id) {
        return UsuarioResponse.from(usuarios.buscarPorId(id));
    }

    @PutMapping("/{id}/habilitacao-professor")
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse habilitarProfessor(@PathVariable Long id) {
        return UsuarioResponse.from(usuarios.habilitarProfessor(id));
    }
}
