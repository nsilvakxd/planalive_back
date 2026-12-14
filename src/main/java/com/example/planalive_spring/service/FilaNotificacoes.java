package com.example.planalive_spring.service;

import com.example.planalive_spring.model.EventoNotificacao;
import com.example.planalive_spring.model.SalaAula;
import com.example.planalive_spring.repository.EventoNotificacaoRepository;
import com.example.planalive_spring.repository.UsuarioRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Enfileira avisos na mesma transação da ação que os origina: se a ação for desfeita, o aviso também é.
 * A distribuição aos destinatários ocorre depois, em segundo plano ({@link DistribuidorNotificacoes}).
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class FilaNotificacoes {
    private final EventoNotificacaoRepository fila;
    private final UsuarioRepository usuarios;

    public FilaNotificacoes(EventoNotificacaoRepository fila, UsuarioRepository usuarios) {
        this.fila = fila;
        this.usuarios = usuarios;
    }

    public void paraTurma(String tipo, SalaAula turma, Long referencia, String titulo, String mensagem) {
        salvar(tipo, turma == null ? null : turma.getId(), referencia, null, titulo, mensagem);
    }

    public void paraUsuario(String tipo, Long usuario, SalaAula turma, String titulo, String mensagem) {
        salvar(tipo, turma == null ? null : turma.getId(), null, usuario, titulo, mensagem);
    }

    private void salvar(String tipo, Long turma, Long referencia, Long destinatario, String titulo, String mensagem) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        Long autor = auth == null ? null : usuarios.idPorEmail(auth.getName()).orElse(null);
        if (destinatario != null && destinatario.equals(autor)) return;
        fila.save(new EventoNotificacao(tipo, turma, referencia, destinatario, autor, limitar(titulo, 255), limitar(mensagem, 500)));
    }

    private static String limitar(String texto, int tamanho) {
        if (texto == null) return null;
        var limpo = texto.strip().replaceAll("\\s+", " ");
        return limpo.length() <= tamanho ? limpo : limpo.substring(0, tamanho - 1) + "…";
    }
}
