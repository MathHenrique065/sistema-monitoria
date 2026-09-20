package com.lab_programacao.sistema_monitoria.entity;

import jakarta.persistence.*;
import java.time.Instant;
import com.lab_programacao.sistema_monitoria.enums.*;

@Entity
@Table(name = "turma")
public class Turma {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titulo;

    @Column(nullable = false)
    private String periodoLetivo;

    @Column(nullable = false)
    private String fusoHorario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusTurma status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "disciplina_id", nullable = false)
    private Disciplina disciplina;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professor_responsavel_id", nullable = false)
    private Usuario professorResponsavel;

    protected Turma() {}

    public Turma(String titulo, String periodoLetivo, String fusoHorario, StatusTurma status, Disciplina disciplina, Usuario professorResponsavel) {
        this.titulo = titulo;
        this.periodoLetivo = periodoLetivo;
        this.fusoHorario = fusoHorario;
        this.status = status;
        this.disciplina = disciplina;
        this.professorResponsavel = professorResponsavel;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getPeriodoLetivo() { return periodoLetivo; }
    public String getFusoHorario() { return fusoHorario; }
    public StatusTurma getStatus() { return status; }
    public Disciplina getDisciplina() { return disciplina; }
    public Usuario getProfessorResponsavel() { return professorResponsavel; }

    public void ativar() { this.status = StatusTurma.ATIVA; }
}
