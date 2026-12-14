package com.example.planalive_spring.controller;

import com.example.planalive_spring.model.EventoNotificacao;
import com.example.planalive_spring.model.Notificacao;
import com.example.planalive_spring.model.Usuario;
import com.example.planalive_spring.repository.EventoNotificacaoRepository;
import com.example.planalive_spring.repository.NotificacaoRepository;
import com.example.planalive_spring.repository.UsuarioRepository;
import com.example.planalive_spring.security.PerfilMapper;
import com.example.planalive_spring.security.PerfilUsuario;
import com.example.planalive_spring.service.CaixaComunicados;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {
    private static final String COMUNICADO = "COMUNICADO";
    public record Item(Long id, String tipo, String titulo, String mensagem, Long turmaId, Long referenciaId,
                       LocalDateTime criadaEm, boolean lida) {}
    public record Caixa(long naoLidas, long comunicadosNaoLidos, List<Item> itens, Fila fila) {}
    /** canal: APLICACAO (distribuição do aviso) ou EMAIL (cópia enviada ao destinatário). */
    public record Falha(Long id, String canal, String tipo, String titulo, String destinatario, int tentativas,
                        String erro, LocalDateTime criadoEm) {}
    public record Fila(long pendentes, long emailsPendentes, long emailsEnviados, long falhas, List<Falha> ultimasFalhas) {}

    private final NotificacaoRepository notificacoes;
    private final EventoNotificacaoRepository fila;
    private final UsuarioRepository usuarios;
    private final CaixaComunicados caixaComunicados;

    public NotificacaoController(NotificacaoRepository notificacoes, EventoNotificacaoRepository fila,
                                 UsuarioRepository usuarios, CaixaComunicados caixaComunicados) {
        this.notificacoes = notificacoes;
        this.fila = fila;
        this.usuarios = usuarios;
        this.caixaComunicados = caixaComunicados;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Caixa caixa(Authentication auth) {
        var usuario = usuario(auth);
        var itens = notificacoes.findTop30ByUsuarioIdAndTipoNotOrderByCriadaEmDescIdDesc(usuario.getId(), COMUNICADO).stream()
                .map(n -> new Item(n.getId(), n.getTipo(), n.getTitulo(), n.getMensagem(), n.getTurmaId(),
                        n.getReferenciaId(), n.getCriadaEm(), n.getLidaEm() != null))
                .toList();
        return new Caixa(notificacoes.countByUsuarioIdAndTipoNotAndLidaEmIsNull(usuario.getId(), COMUNICADO),
                caixaComunicados.naoLidos(usuario), itens, admin(usuario) ? fila() : null);
    }

    @PostMapping("/{id}/lida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void marcarLida(@PathVariable Long id, Authentication auth) {
        notificacoes.findByIdAndUsuarioId(id, usuario(auth).getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND))
                .marcarLida();
    }

    @PostMapping("/lidas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void marcarTodas(Authentication auth) {
        notificacoes.marcarTodas(usuario(auth).getId(), LocalDateTime.now());
    }

    @PostMapping("/fila/{canal}/{id}/reprocessar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void reprocessar(@PathVariable String canal, @PathVariable Long id, Authentication auth) {
        if (!admin(usuario(auth))) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var naoEncontrado = new ResponseStatusException(HttpStatus.NOT_FOUND);
        switch (canal.toUpperCase(java.util.Locale.ROOT)) {
            case "APLICACAO" -> fila.findById(id).filter(e -> EventoNotificacao.FALHOU.equals(e.getStatus()))
                    .orElseThrow(() -> naoEncontrado).reprocessar();
            case "EMAIL" -> notificacoes.findById(id).filter(n -> Notificacao.EMAIL_FALHOU.equals(n.getEmailStatus()))
                    .orElseThrow(() -> naoEncontrado).reprocessarEmail();
            default -> throw naoEncontrado;
        }
    }

    private Fila fila() {
        var falhas = new java.util.ArrayList<Falha>();
        fila.findTop20ByStatusOrderByIdDesc(EventoNotificacao.FALHOU).forEach(e -> falhas.add(new Falha(e.getId(),
                "APLICACAO", e.getTipo(), e.getTitulo(), null, e.getTentativas(), e.getErro(), e.getCriadoEm())));
        var emails = notificacoes.findTop20ByEmailStatusOrderByIdDesc(Notificacao.EMAIL_FALHOU);
        var nomes = usuarios.findAllById(emails.stream().map(Notificacao::getUsuarioId).toList()).stream()
                .collect(java.util.stream.Collectors.toMap(Usuario::getId, Usuario::getNome));
        emails.forEach(n -> falhas.add(new Falha(n.getId(), "EMAIL", n.getTipo(), n.getTitulo(),
                nomes.get(n.getUsuarioId()), n.getEmailTentativas(), n.getEmailErro(), n.getCriadaEm())));
        falhas.sort(java.util.Comparator.comparing(Falha::criadoEm).reversed());
        return new Fila(fila.countByStatus(EventoNotificacao.PENDENTE),
                notificacoes.countByEmailStatus(Notificacao.EMAIL_PENDENTE),
                notificacoes.countByEmailStatus(Notificacao.EMAIL_ENVIADO),
                fila.countByStatus(EventoNotificacao.FALHOU) + notificacoes.countByEmailStatus(Notificacao.EMAIL_FALHOU),
                falhas.size() > 20 ? falhas.subList(0, 20) : falhas);
    }

    private static boolean admin(Usuario usuario) {
        return PerfilMapper.perfil(usuario) == PerfilUsuario.ADMIN;
    }

    private Usuario usuario(Authentication auth) {
        return usuarios.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
