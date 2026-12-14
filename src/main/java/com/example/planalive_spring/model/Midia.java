package com.example.planalive_spring.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "midias", uniqueConstraints = @UniqueConstraint(
        name = "uk_midia_proprietario_arquivo", columnNames = {"proprietario_id", "arquivo_hash"}))
@Data
public class Midia {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String tipo;
    private String hashArquivo;
    private String nome;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proprietario_id")
    private Usuario proprietario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "arquivo_hash")
    private ArquivoImagem arquivo;

    @ManyToOne
    @JoinColumn(name = "plano_aula_id")
    private PlanoDeAula planoDeAula;
}
