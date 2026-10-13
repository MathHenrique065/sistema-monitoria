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
@RequestMapping("/api/auth")
public class AuthController {
    private final UsuarioService usuarios;
    public AuthController(UsuarioService usuarios) { this.usuarios = usuarios; }

    @GetMapping("/csrf")
    public CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getHeaderName(), token.getParameterName(), token.getToken());
    }

    @PostMapping("/cadastro")
    public ResponseEntity<UsuarioResponse> cadastrar(@Valid @RequestBody UsuarioRequest request) {
        var usuario = usuarios.cadastrar(request.nome(), request.email(), request.senha());
        return ResponseEntity.created(URI.create("/api/usuarios/" + usuario.getId()))
                .body(UsuarioResponse.from(usuario));
    }

    @GetMapping("/me")
    public UsuarioResponse me(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return UsuarioResponse.from(usuarios.buscarPorId(usuario.getId()));
    }

    public record CsrfResponse(String headerName, String parameterName, String token) {}
}
