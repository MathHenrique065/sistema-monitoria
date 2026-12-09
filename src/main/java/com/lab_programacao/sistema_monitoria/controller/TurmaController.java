package com.lab_programacao.sistema_monitoria.controller;

import com.lab_programacao.sistema_monitoria.dto.TurmaRequest;
import com.lab_programacao.sistema_monitoria.dto.TurmaResponse;
import com.lab_programacao.sistema_monitoria.security.UsuarioAutenticado;
import com.lab_programacao.sistema_monitoria.service.TurmaService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/turmas")
public class TurmaController {
    private final TurmaService turmas;

    public TurmaController(TurmaService turmas) {
        this.turmas = turmas;
    }

    @PostMapping
    public ResponseEntity<TurmaResponse> criar(
            @Valid @RequestBody TurmaRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        var turma = turmas.criar(
                request.titulo(),
                request.periodoLetivo(),
                request.fusoHorario(),
                request.disciplinaId(),
                usuario.getId());
        return ResponseEntity.created(URI.create("/api/turmas/" + turma.getId()))
                .body(TurmaResponse.from(turma));
    }

    @GetMapping("/{id}")
    public TurmaResponse buscar(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return TurmaResponse.from(turmas.buscarPorId(id, usuario.getId()));
    }

    @GetMapping
    public List<TurmaResponse> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return turmas.listarPorUsuario(usuario.getId()).stream()
                .map(TurmaResponse::from)
                .toList();
    }

    @PutMapping("/{id}/ativacao")
    public TurmaResponse ativar(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return TurmaResponse.from(turmas.ativar(id, usuario.getId()));
    }
}
