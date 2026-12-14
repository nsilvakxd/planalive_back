package com.example.planalive_spring.controller;

import com.example.planalive_spring.model.*;
import com.example.planalive_spring.model.enums.TipoComunicado;
import com.example.planalive_spring.repository.ComunicadoRepository;
import com.example.planalive_spring.repository.LeituraComunicadoRepository;
import com.example.planalive_spring.repository.NotificacaoRepository;
import com.example.planalive_spring.repository.SalaAulaRepository;
import com.example.planalive_spring.repository.UsuarioRepository;
import com.example.planalive_spring.security.PerfilMapper;
import com.example.planalive_spring.security.PerfilUsuario;
import com.example.planalive_spring.service.AcessoTurma;
import com.example.planalive_spring.service.CaixaComunicados;
import com.example.planalive_spring.service.Destinatarios;
import com.example.planalive_spring.service.FilaNotificacoes;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/comunicados")
public class ComunicadoController {
    public record Requisicao(String titulo, String conteudo, Long salaAulaId, Long responsavelId) {}
    public record Resposta(Long id, String title, String body, String by, LocalDateTime when, String type, String targetClass,
                           Long salaAulaId, boolean podeEditar, Long responsavelId, Boolean lido,
                           Integer leituras, Integer destinatarios) {}
    public record Destinatario(Long id, String nome) {}
    public record Leitura(Long id, String nome, LocalDateTime lidoEm) {}
    public record Lidos(List<Long> ids) {}
    private final ComunicadoRepository comunicados;
    private final UsuarioRepository usuarios;
    private final SalaAulaRepository salas;
    private final AcessoTurma acesso;
    private final CaixaComunicados caixa;
    private final LeituraComunicadoRepository leituras;
    private final NotificacaoRepository notificacoes;
    private final Destinatarios destinatarios;
    private final FilaNotificacoes fila;

    private final com.example.planalive_spring.service.RegistroAtividades atividades;
    public ComunicadoController(ComunicadoRepository comunicados, UsuarioRepository usuarios, SalaAulaRepository salas, AcessoTurma acesso, com.example.planalive_spring.service.RegistroAtividades atividades,
                                CaixaComunicados caixa, LeituraComunicadoRepository leituras, NotificacaoRepository notificacoes,
                                Destinatarios destinatarios, FilaNotificacoes fila) {
        this.atividades = atividades;
        this.comunicados = comunicados;
        this.usuarios = usuarios;
        this.salas = salas;
        this.acesso = acesso;
        this.caixa = caixa;
        this.leituras = leituras;
        this.notificacoes = notificacoes;
        this.destinatarios = destinatarios;
        this.fila = fila;
    }

    @GetMapping @Transactional(readOnly = true)
    public List<Resposta> listar(Authentication auth) {
        Usuario usuario = usuario(auth);
        var visiveis = caixa.visiveis(usuario);
        var lidos = leituras.lidosPor(usuario.getId());
        var editaveis = visiveis.stream().filter(c -> caixa.podeEditar(c, usuario)).map(Comunicado::getId).toList();
        var leiturasPorComunicado = editaveis.isEmpty() ? java.util.Map.<Long, List<LeituraComunicado>>of()
                : leituras.findByComunicadoIdIn(editaveis).stream().collect(Collectors.groupingBy(LeituraComunicado::getComunicadoId));
        return visiveis.stream().map(c -> {
            // null: o usuário não é destinatário (autor, administrador), então não há leitura a confirmar.
            Boolean lido = caixa.ehDestinatario(c, usuario) ? lidos.contains(c.getId()) : null;
            if (!caixa.podeEditar(c, usuario)) return dto(c, usuario, lido, null, null);
            var alvo = destinatarios.doComunicado(c).stream().map(Usuario::getId).collect(Collectors.toSet());
            int lidas = (int) leiturasPorComunicado.getOrDefault(c.getId(), List.of()).stream()
                    .filter(l -> alvo.contains(l.getUsuarioId())).count();
            return dto(c, usuario, lido, lidas, alvo.size());
        }).toList();
    }

    @PostMapping("/leituras") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarLidos(@RequestBody Lidos req, Authentication auth) {
        caixa.marcarLidos(usuario(auth), req == null || req.ids() == null ? List.of() : req.ids());
    }

    /** Situação de leitura por destinatário; disponível a quem pode editar o comunicado. */
    @GetMapping("/{id}/leituras") @Transactional(readOnly = true)
    public List<Leitura> leituras(@PathVariable Long id, Authentication auth) {
        var c = exigirComunicadoEditavel(id, usuario(auth));
        var lidas = leituras.findByComunicadoIdIn(List.of(id)).stream()
                .collect(Collectors.toMap(LeituraComunicado::getUsuarioId, LeituraComunicado::getLidoEm, (a, b) -> a));
        return destinatarios.doComunicado(c).stream()
                .map(u -> new Leitura(u.getId(), u.getNome(), lidas.get(u.getId())))
                .sorted(Comparator.comparing((Leitura l) -> l.lidoEm() != null).thenComparing(Leitura::nome, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @GetMapping("/turmas/{id}/destinatarios")
    @Transactional(readOnly = true)
    public List<Destinatario> destinatarios(@PathVariable Long id, Authentication auth) {
        var usuario = usuario(auth);
        exigirEditor(usuario);
        var turma = salas.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!acesso.podeAcessar(usuario, turma)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return usuarios.findDestinatariosDaTurma(id).stream()
                .map(r -> new Destinatario(r.getId(), r.getNome())).toList();
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED) @Transactional
    public Resposta criar(@RequestBody Requisicao req, Authentication auth) {
        Usuario usuario = usuario(auth); exigirEditor(usuario);
        Comunicado c = new Comunicado();
        atualizarConteudo(c, req, usuario);
        c.setDataEnvio(LocalDateTime.now());
        if (usuario instanceof Docente docente) c.setDocente(docente);
        comunicados.save(c);
        atividades.registrar(c.getSalaAula(),"AVISO_CRIAR",c.getId(),"Comunicado");
        fila.paraTurma("COMUNICADO", c.getSalaAula(), c.getId(), "Novo comunicado: " + req.titulo(),
                usuario.getNome() + " · " + req.conteudo());
        return dto(c, usuario, null, 0, null);
    }
    @PutMapping("/{id}") @Transactional
    public Resposta atualizar(@PathVariable Long id, @RequestBody Requisicao req, Authentication auth) {
        Usuario usuario = usuario(auth); exigirEditor(usuario);
        Comunicado c = exigirComunicadoEditavel(id, usuario);
        atualizarConteudo(c, req, usuario);
        comunicados.save(c);
        atividades.registrar(c.getSalaAula(),"AVISO_EDITAR",id,"Comunicado");
        return dto(c, usuario, null, null, null);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
    public void excluir(@PathVariable Long id, Authentication auth) {
        var c = exigirComunicadoEditavel(id, usuario(auth));
        c.setExcluidoEm(LocalDateTime.now());
        notificacoes.removerDoComunicado(id);
        atividades.registrar(c.getSalaAula(),"AVISO_EXCLUIR",id,"Comunicado");
    }

    private Comunicado exigirComunicadoEditavel(Long id, Usuario usuario) {
        var comunicado = comunicados.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!caixa.podeEditar(comunicado, usuario)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return comunicado;
    }

    private void atualizarConteudo(Comunicado c, Requisicao req, Usuario usuario) {
        if (req.titulo() == null || req.titulo().isBlank() || req.conteudo() == null || req.conteudo().isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Título e conteúdo são obrigatórios.");
        c.setConteudo(req.titulo().trim() + "\n" + req.conteudo().trim());
        c.setTipo(req.salaAulaId() == null ? TipoComunicado.GERAL : TipoComunicado.DIRECIONADO);
        var turma = req.salaAulaId() == null ? null : salas.findById(req.salaAulaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Turma não encontrada."));
        if (turma != null && !acesso.podeAcessar(usuario, turma)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Comunicado fora das turmas do seu perfil.");
        }
        c.setSalaAula(turma);
        c.setDestinatario(null);
        if (req.responsavelId() != null) {
            if (turma == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione a turma do responsável.");
            c.setDestinatario(usuarios.findDestinatariosDaTurma(turma.getId()).stream()
                    .filter(r -> req.responsavelId().equals(r.getId())).findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Responsável sem vínculo com a turma.")));
        }
    }
    private Usuario usuario(Authentication auth) { return usuarios.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED)); }
    private void exigirEditor(Usuario u) { var p = PerfilMapper.perfil(u); if (p != PerfilUsuario.ADMIN && !p.name().startsWith("DOCENTE_")) throw new ResponseStatusException(HttpStatus.FORBIDDEN); }
    private Resposta dto(Comunicado c, Usuario usuario, Boolean lido, Integer lidas, Integer alvo) {
        String[] parts = c.getConteudo() == null ? new String[]{"", ""} : c.getConteudo().split("\\n", 2);
        var turma = c.getSalaAula();
        var destinatario = c.getDestinatario();
        return new Resposta(c.getId(), parts[0], parts.length > 1 ? parts[1] : "",
                c.getDocente() == null ? "Administrador" : c.getDocente().getNome(), c.getDataEnvio(),
                turma == null ? "Geral" : destinatario == null ? "Turma" : "Responsável",
                turma == null ? "Toda a Escola" : turma.getNome(), turma == null ? null : turma.getId(),
                caixa.podeEditar(c, usuario), destinatario == null ? null : destinatario.getId(), lido, lidas, alvo);
    }
}
