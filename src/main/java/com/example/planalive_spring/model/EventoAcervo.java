package com.example.planalive_spring.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "auditoria_acervo")
public class EventoAcervo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long turmaId;
    private Long planoId;
    private Long auxiliarId;
    private String operador;
    private String acao;
    private Instant ocorridoEm;
    protected EventoAcervo() {}
    public EventoAcervo(Long turmaId, Long planoId, Long auxiliarId, String operador, String acao) {
        this.turmaId = turmaId;
        this.planoId = planoId;
        this.auxiliarId = auxiliarId;
        this.operador = operador;
        this.acao = acao;
        this.ocorridoEm = Instant.now();
    }
}
