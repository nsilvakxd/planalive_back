package com.example.planalive_spring.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "blocos_plano_aula")
public class BlocoPlanoAula {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plano_id", nullable = false)
    private PlanoDeAula planoDeAula;

    @Column(nullable = false)
    private Integer ordem;

    @Column(nullable = false, length = 30)
    private String tipo;

    @Column(columnDefinition = "TEXT")
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String valor;

    private String horario;
    private String dataDia;
    private String imagem;
    private String alinhamentoImagem;
    private Integer larguraImagem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "midia_id")
    private Midia midia;
    private Integer linhas;
    private Integer colunas;

    @ElementCollection
    @CollectionTable(name = "bloco_plano_itens", joinColumns = @JoinColumn(name = "bloco_id"))
    @OrderColumn(name = "posicao")
    @Column(name = "texto", columnDefinition = "TEXT")
    private List<String> itens = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public PlanoDeAula getPlanoDeAula() { return planoDeAula; }
    public void setPlanoDeAula(PlanoDeAula planoDeAula) { this.planoDeAula = planoDeAula; }
    public Integer getOrdem() { return ordem; }
    public void setOrdem(Integer ordem) { this.ordem = ordem; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getValor() { return valor; }
    public void setValor(String valor) { this.valor = valor; }
    public String getHorario() { return horario; }
    public void setHorario(String horario) { this.horario = horario; }
    public String getDataDia() { return dataDia; }
    public void setDataDia(String dataDia) { this.dataDia = dataDia; }
    public String getImagem() { return imagem; }
    public void setImagem(String imagem) { this.imagem = imagem; }
    public Midia getMidia() { return midia; }
    public void setMidia(Midia midia) { this.midia = midia; }
    public Integer getLarguraImagem() { return larguraImagem; }
    public void setLarguraImagem(Integer larguraImagem) { this.larguraImagem = larguraImagem; }
    public String getAlinhamentoImagem() { return alinhamentoImagem; }
    public void setAlinhamentoImagem(String alinhamentoImagem) { this.alinhamentoImagem = alinhamentoImagem; }
    public Integer getLinhas() { return linhas; }
    public void setLinhas(Integer linhas) { this.linhas = linhas; }
    public Integer getColunas() { return colunas; }
    public void setColunas(Integer colunas) { this.colunas = colunas; }
    public List<String> getItens() { return itens; }
    public void setItens(List<String> itens) { this.itens = itens; }
}
