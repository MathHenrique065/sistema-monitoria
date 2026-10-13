package com.lab_programacao.sistema_monitoria.entity;

import jakarta.persistence.*;
import java.time.Instant;
import com.lab_programacao.sistema_monitoria.enums.*;

@Entity
@Table(name = "usuario")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @Column(length = 100)
    private String senhaHash;

    @Column(nullable = false)
    private boolean professorHabilitado;

    @Column(nullable = false)
    private boolean administrador;

    public String getSenhaHash() { return senhaHash; }
    public boolean isProfessorHabilitado() { return professorHabilitado; }
    public boolean isAdministrador() { return administrador; }
    public void definirSenhaHash(String hash) { this.senhaHash = hash; }
    public void habilitarProfessor() { this.professorHabilitado = true; }
    public void habilitarAdministrador() { this.administrador = true; }

    protected Usuario() {}

    public Usuario(String nome, String email) {
        this.nome = nome;
        this.email = email;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
}
