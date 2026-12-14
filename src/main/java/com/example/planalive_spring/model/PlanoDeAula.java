package com.example.planalive_spring.model;

import com.example.planalive_spring.model.enums.StatusPlano;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

@Entity
@Table(name = "planos_aula")
public class PlanoDeAula {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String titulo;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean compartilhado;
    public boolean isCompartilhado() { return compartilhado; }
    public void setCompartilhado(boolean valor) { compartilhado = valor; }

    @Column(columnDefinition = "TEXT")
    private String objetivo;

    @Column(columnDefinition = "TEXT")
    private String metodologia;

    private String componenteCurricular;
    private String turmaNome;
    private String tema;
    private String professores;
    private String auxiliares;
    private String unidadeEscolar;
    private String periodoPlanejamento;

    @Enumerated(EnumType.STRING)
    private StatusPlano status;

    private LocalDateTime dataCriacao;
    private LocalDateTime excluidoEm;

    // Controle de versão do conteúdo: cada salvamento confere e incrementa este número.
    @Column(nullable = false, columnDefinition = "bigint default 0")
    private long versao;
    private LocalDateTime alteradoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "alterado_por_id")
    private Usuario alteradoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sala_aula_id")
    private SalaAula salaAula;

    @ElementCollection
    @CollectionTable(name = "plano_bncc_codigos", joinColumns = @JoinColumn(name = "plano_id"))
    @Column(name = "codigo", nullable = false)
    private List<String> codigosBNCC = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name="plano_bncc_ignorados", joinColumns=@JoinColumn(name="plano_id"))
    @Column(name="codigo")
    public java.util.Set<String> bnccIgnoradas = new java.util.HashSet<>();

    @ElementCollection
    @CollectionTable(name="plano_bncc_contextos", joinColumns=@JoinColumn(name="plano_id"))
    @MapKeyColumn(name="codigo")
    @Column(name="contexto", columnDefinition="text")
    public java.util.Map<String,String> bnccContextos = new java.util.HashMap<>();

    public Boolean bnccRevisao;
    public Long bnccRevisaoId;

    @OneToMany(mappedBy = "planoDeAula", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordem ASC")
    private List<BlocoPlanoAula> blocos = new ArrayList<>();

    @ManyToOne
    @JoinColumn(name = "acervo_id")
    private Acervo acervo;

    @ManyToMany
    @JoinTable(
        name = "plano_habilidade",
        joinColumns = @JoinColumn(name = "plano_id"),
        inverseJoinColumns = @JoinColumn(name = "habilidade_id")
    )
    private List<HabilidadeBNCC> habilidadesBNCC = new ArrayList<>();

    @OneToMany(mappedBy = "planoDeAula", cascade = CascadeType.ALL)
    private List<Midia> midias;

    @OneToMany(mappedBy = "planoDeAula", cascade = CascadeType.ALL)
    private List<DocumentoExportado> documentosExportados;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getObjetivo() { return objetivo; }
    public void setObjetivo(String objetivo) { this.objetivo = objetivo; }
    public String getMetodologia() { return metodologia; }
    public void setMetodologia(String metodologia) { this.metodologia = metodologia; }
    public String getComponenteCurricular() { return componenteCurricular; }
    public void setComponenteCurricular(String componenteCurricular) { this.componenteCurricular = componenteCurricular; }
    public String getTurmaNome() { return turmaNome; }
    public void setTurmaNome(String turmaNome) { this.turmaNome = turmaNome; }
    public String getTema() { return tema; }
    public void setTema(String tema) { this.tema = tema; }
    public String getProfessores() { return professores; }
    public void setProfessores(String professores) { this.professores = professores; }
    public String getAuxiliares() { return auxiliares; }
    public void setAuxiliares(String auxiliares) { this.auxiliares = auxiliares; }
    public String getUnidadeEscolar() { return unidadeEscolar; }
    public void setUnidadeEscolar(String unidadeEscolar) { this.unidadeEscolar = unidadeEscolar; }
    public String getPeriodoPlanejamento() { return periodoPlanejamento; }
    public void setPeriodoPlanejamento(String periodoPlanejamento) { this.periodoPlanejamento = periodoPlanejamento; }
    public StatusPlano getStatus() { return status; }
    public void setStatus(StatusPlano status) { this.status = status; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public void setDataCriacao(LocalDateTime dataCriacao) { this.dataCriacao = dataCriacao; }
    public void setExcluidoEm(LocalDateTime excluidoEm) { this.excluidoEm = excluidoEm; }
    public long getVersao() { return versao; }
    public LocalDateTime getAlteradoEm() { return alteradoEm; }
    public Usuario getAlteradoPor() { return alteradoPor; }

    public void registrarAlteracao(Usuario usuario) {
        versao++;
        alteradoEm = LocalDateTime.now();
        alteradoPor = usuario;
    }
    public Usuario getAutor() { return autor; }
    public void setAutor(Usuario autor) { this.autor = autor; }
    public SalaAula getSalaAula() { return salaAula; }
    public void setSalaAula(SalaAula salaAula) { this.salaAula = salaAula; }
    public List<String> getCodigosBNCC() { return codigosBNCC; }
    public void setCodigosBNCC(List<String> codigosBNCC) { this.codigosBNCC = codigosBNCC; }
    public List<HabilidadeBNCC> getHabilidadesBNCC() { return habilidadesBNCC; }
    public void setHabilidadesBNCC(List<HabilidadeBNCC> habilidadesBNCC) { this.habilidadesBNCC = habilidadesBNCC; }
    public List<BlocoPlanoAula> getBlocos() { return blocos; }
    public void setBlocos(List<BlocoPlanoAula> blocos) { this.blocos = blocos; }
}
