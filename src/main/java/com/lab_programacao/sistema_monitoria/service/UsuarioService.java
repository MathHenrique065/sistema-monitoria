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
public class UsuarioService {
    private final UsuarioRepository repository;
    private final jakarta.validation.Validator validator;

    public UsuarioService(UsuarioRepository repository, jakarta.validation.Validator validator) {
        this.repository = repository;
        this.validator = validator;
    }

    private record Email(@jakarta.validation.constraints.Email String valor) {}

    @Transactional
    public Usuario cadastrar(String nome, String email) {
        nome = Validacao.texto(nome, "Nome");
        email = Validacao.texto(email, "E-mail").toLowerCase(Locale.ROOT);
        if (!validator.validate(new Email(email)).isEmpty()) throw new RegraNegocioException("E-mail inválido");
        if (repository.existsByEmail(email)) throw new RegraNegocioException("E-mail já cadastrado");
        return repository.save(new Usuario(nome, email));
    }
    @Transactional(readOnly = true)
    public Usuario buscarPorId(Long id) {
        return repository.findById(Validacao.id(id)).orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }
    @Transactional(readOnly = true)
    public List<Usuario> listar() { return repository.findAll(); }

}
