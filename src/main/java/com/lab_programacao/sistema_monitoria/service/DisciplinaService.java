package com.lab_programacao.sistema_monitoria.service;

import com.lab_programacao.sistema_monitoria.entity.*;
import com.lab_programacao.sistema_monitoria.enums.*;
import com.lab_programacao.sistema_monitoria.exception.*;
import com.lab_programacao.sistema_monitoria.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.time.*;

@Service
public class DisciplinaService {
    private final DisciplinaRepository repository;

    public DisciplinaService(DisciplinaRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Disciplina cadastrar(String nome, String codigo) {
        nome = Validacao.texto(nome, "Nome");
        codigo = Validacao.texto(codigo, "Código").toUpperCase(Locale.ROOT);
        if (repository.existsByCodigo(codigo)) throw new RegraNegocioException("Código já cadastrado");
        return repository.save(new Disciplina(nome, codigo));
    }
    @Transactional(readOnly = true)
    public Disciplina buscarPorId(Long id) {
        return repository.findById(Validacao.id(id)).orElseThrow(() -> new RecursoNaoEncontradoException("Disciplina não encontrada"));
    }
    @Transactional(readOnly = true)
    public List<Disciplina> listar() { return repository.findAll(); }

}
