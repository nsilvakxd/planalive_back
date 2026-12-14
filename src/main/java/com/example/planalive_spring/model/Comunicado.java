package com.example.planalive_spring.model;

import com.example.planalive_spring.model.enums.TipoComunicado;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "comunicados")
@Data
public class Comunicado {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private TipoComunicado tipo;

    @Column(columnDefinition = "TEXT")
    private String conteudo;

    private LocalDateTime dataEnvio;
    private LocalDateTime excluidoEm;

    @ManyToOne
    @JoinColumn(name = "docente_id")
    private Docente docente;

    @ManyToOne
    @JoinColumn(name = "sala_aula_id")
    private SalaAula salaAula;

    @ManyToOne
    @JoinColumn(name = "responsavel_id")
    private Responsavel destinatario;

    public Long getId() { return id; }
    public TipoComunicado getTipo() { return tipo; }
    public void setTipo(TipoComunicado tipo) { this.tipo = tipo; }
    public String getConteudo() { return conteudo; }
    public void setConteudo(String conteudo) { this.conteudo = conteudo; }
    public LocalDateTime getDataEnvio() { return dataEnvio; }
    public void setDataEnvio(LocalDateTime dataEnvio) { this.dataEnvio = dataEnvio; }
    public Docente getDocente() { return docente; }
    public void setDocente(Docente docente) { this.docente = docente; }
    public SalaAula getSalaAula() { return salaAula; }
    public void setSalaAula(SalaAula salaAula) { this.salaAula = salaAula; }
}
