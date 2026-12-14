package com.example.planalive_spring.model;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(name = "arquivos_imagem")
@Getter
public class ArquivoImagem {
    @Id
    @Column(length = 64)
    private String hash;

    @Column(nullable = false)
    private String tipo;

    @Basic(fetch = FetchType.LAZY)
    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] conteudo;
}
