package com.example.planalive_spring.service;

import com.example.planalive_spring.model.*;
import com.example.planalive_spring.repository.ComunicadoRepository;
import com.example.planalive_spring.repository.LeituraComunicadoRepository;
import com.example.planalive_spring.repository.NotificacaoRepository;
import com.example.planalive_spring.security.PerfilMapper;
import com.example.planalive_spring.security.PerfilUsuario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/** Visibilidade e leitura dos comunicados de cada usuário. */
@Service
public class CaixaComunicados {
    private final ComunicadoRepository comunicados;
    private final LeituraComunicadoRepository leituras;
    private final NotificacaoRepository notificacoes;
    private final AcessoTurma acesso;

    public CaixaComunicados(ComunicadoRepository comunicados, LeituraComunicadoRepository leituras,
                            NotificacaoRepository notificacoes, AcessoTurma acesso) {
        this.comunicados = comunicados;
        this.leituras = leituras;
        this.notificacoes = notificacoes;
        this.acesso = acesso;
    }

    @Transactional(readOnly = true)
    public List<Comunicado> visiveis(Usuario usuario) {
        if (PerfilMapper.perfil(usuario) == PerfilUsuario.RESPONSAVEL) {
            var turmas = acesso.listar(usuario).stream().map(SalaAula::getId).toList();
            if (turmas.isEmpty()) return List.of();
            return comunicados.findBySalaAula_IdInAndExcluidoEmIsNullOrderByDataEnvioDesc(turmas).stream()
                    .filter(c -> c.getDestinatario() == null || usuario.getId().equals(c.getDestinatario().getId()))
                    .toList();
        }
        return comunicados.findByExcluidoEmIsNullOrderByDataEnvioDesc().stream()
                .filter(c -> c.getSalaAula() == null || acesso.podeAcessar(usuario, c.getSalaAula()))
                .filter(c -> c.getDestinatario() == null || podeEditar(c, usuario))
                .toList();
    }

    public boolean podeEditar(Comunicado c, Usuario usuario) {
        return PerfilMapper.perfil(usuario) == PerfilUsuario.ADMIN
                || usuario instanceof Docente && c.getDocente() != null
                && usuario.getId().equals(c.getDocente().getId())
                && (c.getSalaAula() == null || acesso.podeAcessar(usuario, c.getSalaAula()));
    }

    /** Responsáveis recebem os avisos das turmas; docentes recebem os avisos gerais da equipe que não escreveram. */
    public boolean ehDestinatario(Comunicado c, Usuario usuario) {
        return switch (PerfilMapper.perfil(usuario)) {
            case RESPONSAVEL -> true;
            case ADMIN -> false;
            default -> c.getSalaAula() == null
                    && (c.getDocente() == null || !c.getDocente().getId().equals(usuario.getId()));
        };
    }

    @Transactional(readOnly = true)
    public long naoLidos(Usuario usuario) {
        var lidos = leituras.lidosPor(usuario.getId());
        return visiveis(usuario).stream().filter(c -> ehDestinatario(c, usuario) && !lidos.contains(c.getId())).count();
    }

    @Transactional
    public void marcarLidos(Usuario usuario, Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) return;
        var agora = LocalDateTime.now();
        var marcados = visiveis(usuario).stream()
                .filter(c -> ids.contains(c.getId()) && ehDestinatario(c, usuario))
                .map(Comunicado::getId).toList();
        marcados.forEach(id -> leituras.registrar(id, usuario.getId(), agora));
        if (!marcados.isEmpty()) notificacoes.marcarComunicados(usuario.getId(), marcados, agora);
    }
}
