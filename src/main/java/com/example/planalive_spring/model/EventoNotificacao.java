package com.example.planalive_spring.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Item da fila de notificações: gravado na mesma transação da ação e distribuído em segundo plano. */
@Entity
@Table(name = "notificacoes_fila", indexes = @Index(name = "ix_fila_pendentes", columnList = "status, proxima_tentativa"))
public class EventoNotificacao {
    public static final String PENDENTE = "PENDENTE", ENTREGUE = "ENTREGUE", FALHOU = "FALHOU";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 40)
    private String tipo;
    private Long turmaId;
    private Long referenciaId;
    private Long destinatarioId;
    private Long autorId;
    @Column(nullable = false)
    private String titulo;
    @Column(length = 500)
    private String mensagem;
    @Column(nullable = false, length = 10)
    private String status = PENDENTE;
    private int tentativas;
    private int entregues;
    @Column(name = "proxima_tentativa")
    private LocalDateTime proximaTentativa;
    private LocalDateTime criadoEm;
    private LocalDateTime entregueEm;
    @Column(length = 500)
    private String erro;

    protected EventoNotificacao() {}

    public EventoNotificacao(String tipo, Long turmaId, Long referenciaId, Long destinatarioId, Long autorId,
                             String titulo, String mensagem) {
        this.tipo = tipo;
        this.turmaId = turmaId;
        this.referenciaId = referenciaId;
        this.destinatarioId = destinatarioId;
        this.autorId = autorId;
        this.titulo = titulo;
        this.mensagem = mensagem;
        this.criadoEm = LocalDateTime.now();
        this.proximaTentativa = criadoEm;
    }

    public void entregue(int quantidade) {
        status = ENTREGUE;
        entregues = quantidade;
        entregueEm = LocalDateTime.now();
        erro = null;
    }

    /** Agenda nova tentativa com espera crescente; após o limite, a entrega fica marcada como falha. */
    public void falhou(String motivo, int limite) {
        tentativas++;
        erro = motivo == null ? "Falha sem detalhe." : motivo.length() > 500 ? motivo.substring(0, 500) : motivo;
        if (tentativas >= limite) {
            status = FALHOU;
            proximaTentativa = null;
        } else {
            proximaTentativa = LocalDateTime.now().plusSeconds(5L << (tentativas - 1));
        }
    }

    public void reprocessar() {
        status = PENDENTE;
        tentativas = 0;
        proximaTentativa = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getTipo() { return tipo; }
    public Long getTurmaId() { return turmaId; }
    public Long getReferenciaId() { return referenciaId; }
    public Long getDestinatarioId() { return destinatarioId; }
    public Long getAutorId() { return autorId; }
    public String getTitulo() { return titulo; }
    public String getMensagem() { return mensagem; }
    public String getStatus() { return status; }
    public int getTentativas() { return tentativas; }
    public int getEntregues() { return entregues; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public LocalDateTime getEntregueEm() { return entregueEm; }
    public String getErro() { return erro; }
}
