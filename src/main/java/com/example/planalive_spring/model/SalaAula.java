package com.example.planalive_spring.model;

import com.example.planalive_spring.model.enums.StatusCicloVidaTurma;
import jakarta.persistence.*;
import lombok.Data;
import java.util.List;
import java.util.ArrayList;
import java.time.LocalDate;

@Entity
@Table(name = "salas_aula")
@Data
public class SalaAula {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String unidadeEscolar;

    @Enumerated(EnumType.STRING)
    private StatusCicloVidaTurma statusCicloVida;
    private LocalDate inicioLetivo;
    private LocalDate fimLetivo;

    @ManyToOne
    @JoinColumn(name = "titular_id")
    private TitularDocente titular;

    @OneToMany(mappedBy = "salaAula")
    private List<AuxiliarDocente> auxiliares;

    @OneToMany(mappedBy = "salaAula")
    private List<SubstitutoDocente> substitutos;

    @ManyToMany
    @JoinTable(
        name = "sala_responsavel",
        joinColumns = @JoinColumn(name = "sala_id"),
        inverseJoinColumns = @JoinColumn(name = "responsavel_id"),
        uniqueConstraints = @UniqueConstraint(name = "uk_sala_responsavel", columnNames = {"sala_id", "responsavel_id"})
    )
    private List<Responsavel> responsaveis = new ArrayList<>();

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "acervo_id")
    private Acervo acervoColaborativo;

    @ElementCollection
    @CollectionTable(name = "acervo_auxiliares", joinColumns = @JoinColumn(name = "sala_id"))
    @Column(name = "auxiliar_id", nullable = false)
    private java.util.Set<Long> leitoresAcervo = new java.util.HashSet<>();

    @OneToMany(mappedBy = "salaAula")
    private List<Comunicado> comunicados;

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getUnidadeEscolar() { return unidadeEscolar; }
    public void setUnidadeEscolar(String unidadeEscolar) { this.unidadeEscolar = unidadeEscolar; }
    public TitularDocente getTitular() { return titular; }
    public void setTitular(TitularDocente titular) { this.titular = titular; }
    public List<Responsavel> getResponsaveis() { return responsaveis; }
    public void setResponsaveis(List<Responsavel> responsaveis) { this.responsaveis = responsaveis; }
}
