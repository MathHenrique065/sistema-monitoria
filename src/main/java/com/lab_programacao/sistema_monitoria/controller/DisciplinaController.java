package com.lab_programacao.sistema_monitoria.controller;

import com.lab_programacao.sistema_monitoria.dto.DisciplinaRequest;
import com.lab_programacao.sistema_monitoria.dto.DisciplinaResponse;
import com.lab_programacao.sistema_monitoria.security.UsuarioAutenticado;
import com.lab_programacao.sistema_monitoria.service.DisciplinaService;
import com.lab_programacao.sistema_monitoria.service.UsuarioService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/disciplinas")
public class DisciplinaController {
    private final DisciplinaService disciplinas;
    private final UsuarioService usuarios;

    public DisciplinaController(DisciplinaService disciplinas, UsuarioService usuarios) {
        this.disciplinas = disciplinas;
        this.usuarios = usuarios;
    }

    @PostMapping
    public ResponseEntity<DisciplinaResponse> cadastrar(
            @Valid @RequestBody DisciplinaRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        usuarios.exigirProfessorHabilitado(usuario.getId());
        var disciplina = disciplinas.cadastrar(request.nome(), request.codigo());
        return ResponseEntity.created(URI.create("/api/disciplinas/" + disciplina.getId()))
                .body(DisciplinaResponse.from(disciplina));
    }

    @GetMapping("/{id}")
    public DisciplinaResponse buscar(@PathVariable Long id) {
        return DisciplinaResponse.from(disciplinas.buscarPorId(id));
    }

    @GetMapping
    public List<DisciplinaResponse> listar() {
        return disciplinas.listar().stream().map(DisciplinaResponse::from).toList();
    }
}
