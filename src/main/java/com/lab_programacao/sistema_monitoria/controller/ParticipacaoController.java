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
@RequestMapping("/api/turmas/{turmaId}/participacoes")
public class ParticipacaoController {
    private final ParticipacaoService participacoes;
    public ParticipacaoController(ParticipacaoService participacoes) { this.participacoes = participacoes; }

    @PostMapping("/alunos")
    public ResponseEntity<ParticipacaoResponse> vincularAluno(@PathVariable Long turmaId,
            @Valid @RequestBody ParticipacaoRequest request, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        var participacao = participacoes.vincularAluno(turmaId, request.usuarioId(), usuario.getId());
        return ResponseEntity.status(201).body(ParticipacaoResponse.from(participacao));
    }

    @PostMapping("/monitores")
    public ResponseEntity<ParticipacaoResponse> vincularMonitor(@PathVariable Long turmaId,
            @Valid @RequestBody ParticipacaoRequest request, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        var participacao = participacoes.vincularMonitor(turmaId, request.usuarioId(), usuario.getId());
        return ResponseEntity.status(201).body(ParticipacaoResponse.from(participacao));
    }

    @GetMapping
    public List<ParticipacaoResponse> listar(@PathVariable Long turmaId, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return participacoes.listarPorTurma(turmaId, usuario.getId()).stream().map(ParticipacaoResponse::from).toList();
    }
}
