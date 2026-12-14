package com.example.planalive_spring.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "vinculos_responsavel_turma", uniqueConstraints =
        @UniqueConstraint(name = "uk_responsavel_turma_aluno", columnNames = {"responsavel_id", "turma_id", "aluno_nome"}))
public class VinculoResponsavelTurma {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "responsavel_id", nullable = false)
    private Responsavel responsavel;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "turma_id", nullable = false)
    private SalaAula turma;
    @Column(name = "aluno_nome", nullable = false)
    private String alunoNome;
    @Column(nullable = false)
    private String vinculadoPor;
    @Column(nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    public VinculoResponsavelTurma() {}
    public VinculoResponsavelTurma(Responsavel responsavel, SalaAula turma, String alunoNome, String vinculadoPor) {
        this.responsavel = responsavel; this.turma = turma; this.alunoNome = alunoNome;
        this.vinculadoPor = vinculadoPor; this.criadoEm = LocalDateTime.now();
    }
    public Long getId() { return id; }
    public Responsavel getResponsavel() { return responsavel; }
    public SalaAula getTurma() { return turma; }
    public String getAlunoNome() { return alunoNome; }
    public void setAlunoNome(String alunoNome) { this.alunoNome = alunoNome; }
    public String getVinculadoPor() { return vinculadoPor; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
}
