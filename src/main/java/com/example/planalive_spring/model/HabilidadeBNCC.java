package com.example.planalive_spring.model;

import jakarta.persistence.*;
import lombok.Data;
import java.util.List;

@Entity
@Table(name = "habilidades_bncc")
@Data
public class HabilidadeBNCC {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    private String categoria;
    private String etapa;
    private Integer paginaMec;
    public Integer getPaginaMec() { return paginaMec; }
    public void setPaginaMec(Integer paginaMec) { this.paginaMec = paginaMec; }
    private String origem = "MEC";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "docente_id")
    private Usuario docente;

    @ManyToMany(mappedBy = "habilidadesBNCC")
    private List<PlanoDeAula> planosDeAula;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public String getEtapa() { return etapa; }
    public void setEtapa(String etapa) { this.etapa = etapa; }
    public String getOrigem() { return origem; }
    public void setOrigem(String origem) { this.origem = origem; }
    public Usuario getDocente() { return docente; }
    public void setDocente(Usuario docente) { this.docente = docente; }
}
