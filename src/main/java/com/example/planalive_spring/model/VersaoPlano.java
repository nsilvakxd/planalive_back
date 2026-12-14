package com.example.planalive_spring.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Retrato do conteúdo de um plano em uma versão salva, usado no histórico e na restauração. */
@Entity
@Table(name = "planos_versoes",
        uniqueConstraints = @UniqueConstraint(name = "uk_plano_versao", columnNames = {"plano_id", "numero"}))
public class VersaoPlano {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plano_id", nullable = false)
    private Long planoId;

    @Column(nullable = false)
    private long numero;

    private String titulo;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String conteudo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    private LocalDateTime criadoEm;

    protected VersaoPlano() {}

    public VersaoPlano(Long planoId, long numero, String titulo, String conteudo, Usuario autor, LocalDateTime criadoEm) {
        this.planoId = planoId;
        this.numero = numero;
        this.titulo = titulo;
        this.conteudo = conteudo;
        this.autor = autor;
        this.criadoEm = criadoEm;
    }

    public Long getId() { return id; }
    public long getNumero() { return numero; }
    public String getTitulo() { return titulo; }
    public String getConteudo() { return conteudo; }
    public Usuario getAutor() { return autor; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
}
