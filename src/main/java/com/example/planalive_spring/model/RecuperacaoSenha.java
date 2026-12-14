package com.example.planalive_spring.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="recuperacao_senha", indexes=@Index(name="ix_recuperacao_usuario",columnList="usuario_id,criado_em"))
public class RecuperacaoSenha {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="usuario_id")
    @org.hibernate.annotations.OnDelete(action=org.hibernate.annotations.OnDeleteAction.CASCADE)
    private Usuario usuario;
    @Column(name="token_hash", unique=true, length=64)
    private String tokenHash;
    @Column(name="criado_em",nullable=false)
    private Instant criadoEm;
    @Column(nullable=false)
    private Instant expiraEm;
    private Instant utilizadoEm;
    private Instant revogadoEm;
    private long versaoSessao;

    protected RecuperacaoSenha() {}
    public RecuperacaoSenha(Usuario usuario, String hash, Instant agora) {
        this.usuario = usuario;
        versaoSessao = usuario.getVersaoSessao();
        tokenHash = hash;
        criadoEm = agora;
        expiraEm = agora.plusSeconds(900);
    }
    public Instant getExpiraEm() { return expiraEm; }
    public boolean valido(Usuario conta, Instant agora) {
        return utilizadoEm == null && revogadoEm == null && expiraEm.isAfter(agora)
                && versaoSessao == conta.getVersaoSessao();
    }
    public void consumir(Instant agora) {
        utilizadoEm = agora;
        tokenHash = null;
    }
}
