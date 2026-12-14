package com.example.planalive_spring.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Registra, em memória, quem está com o editor de cada plano aberto. Cada editor
 * renova a presença periodicamente; quem para de renovar deixa de ser listado.
 */
@Component
public class PresencaEdicao {
    static final Duration VALIDADE = Duration.ofSeconds(45);

    private record Editor(String nome, Instant visto) {}

    private final Map<Long, Map<Long, Editor>> planos = new ConcurrentHashMap<>();

    /** Renova a presença do usuário e devolve os nomes dos demais editores ativos. */
    public List<String> renovar(Long planoId, Long usuarioId, String nome) {
        var agora = Instant.now();
        var editores = planos.computeIfAbsent(planoId, id -> new ConcurrentHashMap<>());
        editores.put(usuarioId, new Editor(nome, agora));
        editores.values().removeIf(editor -> editor.visto().plus(VALIDADE).isBefore(agora));
        return editores.entrySet().stream()
                .filter(entrada -> !entrada.getKey().equals(usuarioId))
                .map(entrada -> entrada.getValue().nome())
                .sorted()
                .toList();
    }

    public void sair(Long planoId, Long usuarioId) {
        var editores = planos.get(planoId);
        if (editores == null) return;
        editores.remove(usuarioId);
        if (editores.isEmpty()) planos.remove(planoId, editores);
    }
}
