package com.example.planalive_spring.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "auditoria_vinculos_responsaveis")
public class AuditoriaVinculoResponsavel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long responsavelId;
    private String responsavelNome;
    private Long turmaId;
    private String turmaNome;
    private String alunoNome;
    private String operadorEmail;
    private String acao;
    private LocalDateTime criadoEm;

    protected AuditoriaVinculoResponsavel() {}

    public AuditoriaVinculoResponsavel(Long responsavelId, String responsavelNome, Long turmaId,
            String turmaNome, String operadorEmail) {
        this(responsavelId, responsavelNome, turmaId, turmaNome, "", operadorEmail);
    }
    public AuditoriaVinculoResponsavel(Long responsavelId, String responsavelNome, Long turmaId,
            String turmaNome, String alunoNome, String operadorEmail) {
        this.responsavelId = responsavelId;
        this.responsavelNome = responsavelNome;
        this.turmaId = turmaId;
        this.turmaNome = turmaNome;
        this.alunoNome = alunoNome;
        this.operadorEmail = operadorEmail;
        this.criadoEm = LocalDateTime.now();
    }
    public Long getId() { return id; }
    public String getResponsavelNome() { return responsavelNome; }
    public String getTurmaNome() { return turmaNome; }
    public String getAlunoNome() { return alunoNome; }
    public String getOperadorEmail() { return operadorEmail; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public String getAcao() { return acao == null ? "VINCULADO" : acao; }
    public void setAcao(String acao) { this.acao = acao; }
}
