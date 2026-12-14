package com.example.planalive_spring.service;

import com.example.planalive_spring.model.EventoNotificacao;
import com.example.planalive_spring.model.Notificacao;
import com.example.planalive_spring.model.Usuario;
import com.example.planalive_spring.model.enums.StatusPlano;
import com.example.planalive_spring.repository.ComunicadoRepository;
import com.example.planalive_spring.repository.EventoNotificacaoRepository;
import com.example.planalive_spring.repository.NotificacaoRepository;
import com.example.planalive_spring.repository.PlanoDeAulaRepository;
import com.example.planalive_spring.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.web.util.HtmlUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Consumidor da fila de notificações, em duas etapas: (1) distribui cada evento aos destinatários dentro
 * da aplicação; (2) envia a cópia por e-mail. Cada item é processado em transação própria: a falha de um
 * não interrompe os demais e gera nova tentativa com espera crescente até o limite, quando fica marcado
 * como falha para o administrador reprocessar.
 */
@Component
public class DistribuidorNotificacoes {
    static final int TENTATIVAS = 5;
    static final int TENTATIVAS_EMAIL = 8;
    private static final Logger log = LoggerFactory.getLogger(DistribuidorNotificacoes.class);

    private final EventoNotificacaoRepository fila;
    private final NotificacaoRepository notificacoes;
    private final PlanoDeAulaRepository planos;
    private final ComunicadoRepository comunicados;
    private final UsuarioRepository usuarios;
    private final Destinatarios destinatarios;
    private final TransactionTemplate transacao;
    private final JavaMailSender correio;
    private final String url;
    private final String remetente;

    public DistribuidorNotificacoes(EventoNotificacaoRepository fila, NotificacaoRepository notificacoes,
                                    PlanoDeAulaRepository planos, ComunicadoRepository comunicados,
                                    UsuarioRepository usuarios, Destinatarios destinatarios,
                                    TransactionTemplate transacao, JavaMailSender correio,
                                    @Value("${planalive.recuperacao.url:}") String url,
                                    @Value("${planalive.recuperacao.remetente:PlanAlive <nao-responda@planalive.test>}") String remetente) {
        this.correio = correio;
        this.url = url;
        this.remetente = remetente;
        this.fila = fila;
        this.notificacoes = notificacoes;
        this.planos = planos;
        this.comunicados = comunicados;
        this.usuarios = usuarios;
        this.destinatarios = destinatarios;
        this.transacao = transacao;
    }

    @Scheduled(initialDelayString = "${planalive.notificacoes.atraso-inicial-ms:5000}",
            fixedDelayString = "${planalive.notificacoes.intervalo-ms:2000}")
    public void processar() {
        for (Long id : fila.prontos(LocalDateTime.now(), PageRequest.of(0, 50))) {
            try {
                transacao.executeWithoutResult(estado -> entregar(id));
            } catch (RuntimeException erro) {
                log.warn("Entrega da notificação {} falhou: {}", id, erro.toString());
                transacao.executeWithoutResult(estado -> fila.reservar(id).ifPresent(evento -> {
                    evento.falhou(erro.getMessage(), TENTATIVAS);
                    if (EventoNotificacao.FALHOU.equals(evento.getStatus()))
                        log.error("Notificação {} ({}) descartada após {} tentativas.", id, evento.getTipo(), TENTATIVAS);
                }));
            }
        }
    }

    private void entregar(Long id) {
        var evento = fila.reservar(id).orElse(null);
        if (evento == null) return;
        var agora = LocalDateTime.now();
        boolean email = enviaEmail(evento.getTipo());
        int entregues = 0;
        for (Long usuario : destinatarios(evento)) {
            entregues += notificacoes.entregar(evento.getId(), usuario, evento.getTipo(), evento.getTitulo(),
                    evento.getMensagem(), evento.getTurmaId(), referencia(evento), agora,
                    email ? Notificacao.EMAIL_PENDENTE : null, email ? agora : null);
        }
        evento.entregue(entregues);
    }

    /** O e-mail fica ativo quando o endereço da aplicação está configurado, como na recuperação de senha. */
    private boolean enviaEmail(String tipo) {
        return !url.isBlank() && !"PLANO_COMPARTILHADO".equals(tipo);
    }

    /** Segunda etapa: cópia por e-mail. Uma queda do servidor SMTP não atrasa o aviso dentro da aplicação. */
    @Scheduled(initialDelayString = "${planalive.notificacoes.atraso-inicial-ms:5000}",
            fixedDelayString = "${planalive.notificacoes.intervalo-email-ms:5000}")
    public void enviarEmails() {
        for (Long id : notificacoes.emailsProntos(LocalDateTime.now(), PageRequest.of(0, 20))) {
            try {
                transacao.executeWithoutResult(estado -> enviarEmail(id));
            } catch (RuntimeException erro) {
                log.warn("E-mail da notificação {} não enviado: {}", id, erro.toString());
                transacao.executeWithoutResult(estado -> notificacoes.reservarEmail(id).ifPresent(n -> {
                    n.emailFalhou(motivo(erro), TENTATIVAS_EMAIL);
                    if (Notificacao.EMAIL_FALHOU.equals(n.getEmailStatus()))
                        log.error("E-mail da notificação {} marcado como falha após {} tentativas.", id, TENTATIVAS_EMAIL);
                }));
                // Servidor de e-mail fora do ar: os demais aguardam o próximo ciclo em vez de falhar em sequência.
                return;
            }
        }
    }

    /** Motivo legível para o painel do administrador; o detalhe técnico fica no log. */
    private static String motivo(RuntimeException erro) {
        if (erro instanceof org.springframework.mail.MailAuthenticationException)
            return "O servidor de e-mail recusou a autenticação.";
        if (erro instanceof org.springframework.mail.MailException) {
            String texto = String.valueOf(erro.getMessage()).toLowerCase(java.util.Locale.ROOT);
            return texto.contains("connect") || texto.contains("timeout") || texto.contains("timed out")
                    ? "Servidor de e-mail indisponível no momento do envio."
                    : "O servidor de e-mail recusou a mensagem.";
        }
        return "Erro inesperado no envio: " + erro.getClass().getSimpleName() + ".";
    }

    private void enviarEmail(Long id) {
        var notificacao = notificacoes.reservarEmail(id).orElse(null);
        if (notificacao == null) return;
        if (notificacao.getLidaEm() != null) {
            notificacao.emailDispensado();
            return;
        }
        var conta = usuarios.findById(notificacao.getUsuarioId()).orElse(null);
        if (conta == null || conta.getEmail() == null || conta.getEmail().isBlank()) {
            notificacao.emailDispensado();
            return;
        }
        String texto = notificacao.getMensagem() == null ? "" : notificacao.getMensagem();
        correio.send(mime -> {
            var mensagem = new MimeMessageHelper(mime, true, StandardCharsets.UTF_8.name());
            mensagem.setFrom(remetente);
            mensagem.setTo(conta.getEmail());
            mensagem.setSubject("PlanAlive — " + notificacao.getTitulo());
            mensagem.setText(notificacao.getTitulo() + "\n\n" + texto + "\n\nAcesse o PlanAlive para ver os detalhes: " + url,
                    """
                    <div style="font-family:Arial,sans-serif;color:#20243b;max-width:480px;margin:24px auto;padding:24px">
                    <strong style="color:#4f46e5">PLANALIVE</strong>
                    <h2 style="font-size:20px">%s</h2>
                    <p style="line-height:1.5">%s</p>
                    <p><a href="%s" target="_blank" rel="noreferrer" style="display:inline-block;padding:12px 22px;background:#4f46e5;color:white;border-radius:12px;text-decoration:none">Abrir o PlanAlive</a></p>
                    <p style="color:#6b7280;font-size:12px">Você recebeu este aviso porque possui acesso a esta turma no PlanAlive.</p></div>
                    """.formatted(HtmlUtils.htmlEscape(notificacao.getTitulo()), HtmlUtils.htmlEscape(texto),
                            HtmlUtils.htmlEscape(url)));
        });
        notificacao.emailEnviado();
    }

    private static Long referencia(EventoNotificacao evento) {
        return evento.getReferenciaId() != null ? evento.getReferenciaId() : evento.getTurmaId();
    }

    /** Destinatários conferidos no momento da entrega: um plano retirado ou aviso excluído não é mais anunciado. */
    private List<Long> destinatarios(EventoNotificacao evento) {
        var lista = new ArrayList<Usuario>();
        switch (evento.getTipo()) {
            case "PLANO_PUBLICADO" -> planos.findByIdAndExcluidoEmIsNull(evento.getReferenciaId())
                    .filter(p -> p.getStatus() == StatusPlano.PUBLICADO && p.getSalaAula() != null)
                    .ifPresent(p -> {
                        lista.addAll(destinatarios.responsaveisDaTurma(p.getSalaAula()));
                        lista.addAll(destinatarios.docentesDaTurma(p.getSalaAula()));
                    });
            case "PLANO_COMPARTILHADO" -> planos.findByIdAndExcluidoEmIsNull(evento.getReferenciaId())
                    .filter(p -> p.isCompartilhado() && p.getSalaAula() != null)
                    .ifPresent(p -> lista.addAll(destinatarios.docentesDaTurma(p.getSalaAula())));
            case "COMUNICADO" -> comunicados.findByIdAndExcluidoEmIsNull(evento.getReferenciaId())
                    .ifPresent(c -> lista.addAll(destinatarios.doComunicado(c)));
            default -> {
                if (evento.getDestinatarioId() == null)
                    throw new IllegalStateException("Notificação sem destinatário: " + evento.getTipo());
                usuarios.findById(evento.getDestinatarioId()).ifPresent(lista::add);
            }
        }
        return lista.stream().map(Usuario::getId).filter(u -> !Objects.equals(u, evento.getAutorId()))
                .distinct().toList();
    }
}
