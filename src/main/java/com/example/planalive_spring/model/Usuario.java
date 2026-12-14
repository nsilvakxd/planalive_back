package com.example.planalive_spring.model;

import com.example.planalive_spring.model.enums.StatusUsuario;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "usuarios")
@Inheritance(strategy = InheritanceType.JOINED)
@Data
public abstract class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    @Column(unique = true)
    private String email;
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    private StatusUsuario status;

    @Column(nullable = false, columnDefinition = "bigint default 0")
    private long versaoSessao;

    public long getVersaoSessao() { return versaoSessao; }
    public void revogarSessoes() { versaoSessao++; }

    /** Momento da exclusão lógica (RNF.008); nulo enquanto a conta existe. */
    private java.time.LocalDateTime excluidoEm;

    public java.time.LocalDateTime getExcluidoEm() { return excluidoEm; }

    public boolean excluido() { return status == StatusUsuario.EXCLUIDO; }

    /**
     * Exclusão lógica: preserva o registro (autoria de planos, comunicados e auditorias), encerra as sessões
     * e libera o e-mail para um novo cadastro.
     */
    public void excluirLogicamente(java.time.LocalDateTime agora) {
        status = StatusUsuario.EXCLUIDO;
        excluidoEm = agora;
        email = "excluida-" + id + "@conta.invalid";
        revogarSessoes();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSenhaHash() { return senhaHash; }
    public void setSenhaHash(String senhaHash) { this.senhaHash = senhaHash; }
    public StatusUsuario getStatus() { return status; }
    public void setStatus(StatusUsuario status) { this.status = status; }
}
