package com.example.planalive_spring.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notificacoes",
        uniqueConstraints = @UniqueConstraint(name = "uk_notificacao_evento_usuario", columnNames = {"evento_id", "usuario_id"}),
        indexes = {@Index(name = "ix_notificacao_usuario", columnList = "usuario_id, criada_em"),
                @Index(name = "ix_notificacao_email", columnList = "email_status, email_proxima_tentativa")})
public class Notificacao {
    public static final String EMAIL_PENDENTE = "PENDENTE", EMAIL_ENVIADO = "ENVIADO", EMAIL_FALHOU = "FALHOU",
            EMAIL_DISPENSADO = "DISPENSADO";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "evento_id")
    private Long eventoId;
    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;
    @Column(nullable = false, length = 40)
    private String tipo;
    @Column(nullable = false)
    private String titulo;
    @Column(length = 500)
    private String mensagem;
    private Long turmaId;
    private Long referenciaId;
    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;
    private LocalDateTime lidaEm;

    /** Envio por e-mail: nulo quando o aviso só existe na aplicação. */
    @Column(name = "email_status", length = 10)
    private String emailStatus;
    @Column(name = "email_tentativas", columnDefinition = "integer not null default 0")
    private int emailTentativas;
    @Column(name = "email_proxima_tentativa")
    private LocalDateTime emailProximaTentativa;
    private LocalDateTime emailEnviadoEm;
    @Column(length = 500)
    private String emailErro;

    protected Notificacao() {}

    public void marcarLida() {
        if (lidaEm == null) lidaEm = LocalDateTime.now();
    }

    public void emailEnviado() {
        emailStatus = EMAIL_ENVIADO;
        emailEnviadoEm = LocalDateTime.now();
        emailProximaTentativa = null;
        emailErro = null;
    }

    /** Quem já leu o aviso na aplicação não precisa receber o mesmo conteúdo por e-mail. */
    public void emailDispensado() {
        emailStatus = EMAIL_DISPENSADO;
        emailProximaTentativa = null;
    }

    /** Espera crescente de 15 s até 15 min; após o limite, o envio fica marcado como falha. */
    public void emailFalhou(String motivo, int limite) {
        emailTentativas++;
        emailErro = motivo == null ? "Falha sem detalhe." : motivo.length() > 500 ? motivo.substring(0, 500) : motivo;
        if (emailTentativas >= limite) {
            emailStatus = EMAIL_FALHOU;
            emailProximaTentativa = null;
        } else {
            emailProximaTentativa = LocalDateTime.now().plusSeconds(Math.min(900L, 15L << (emailTentativas - 1)));
        }
    }

    public void reprocessarEmail() {
        emailStatus = EMAIL_PENDENTE;
        emailTentativas = 0;
        emailProximaTentativa = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getTipo() { return tipo; }
    public String getTitulo() { return titulo; }
    public String getMensagem() { return mensagem; }
    public Long getTurmaId() { return turmaId; }
    public Long getReferenciaId() { return referenciaId; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
    public LocalDateTime getLidaEm() { return lidaEm; }
    public String getEmailStatus() { return emailStatus; }
    public int getEmailTentativas() { return emailTentativas; }
    public String getEmailErro() { return emailErro; }
}
