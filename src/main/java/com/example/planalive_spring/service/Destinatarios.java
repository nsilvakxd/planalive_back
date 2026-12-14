package com.example.planalive_spring.service;

import com.example.planalive_spring.model.*;
import com.example.planalive_spring.model.enums.StatusUsuario;
import com.example.planalive_spring.repository.UsuarioRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Quem deve receber cada tipo de aviso; resolvido no momento da entrega. */
@Component
public class Destinatarios {
    private final UsuarioRepository usuarios;

    public Destinatarios(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    public List<Usuario> doComunicado(Comunicado c) {
        if (c.getDestinatario() != null) return ativos(List.of(c.getDestinatario()));
        if (c.getSalaAula() != null) return ativos(usuarios.findDestinatariosDaTurma(c.getSalaAula().getId()));
        Long autor = c.getDocente() == null ? null : c.getDocente().getId();
        return usuarios.findAllByOrderByNomeAsc().stream()
                .filter(Docente.class::isInstance)
                .filter(u -> u.getStatus() == StatusUsuario.ATIVO && !u.getId().equals(autor))
                .toList();
    }

    /** Docentes que leem o acervo colaborativo da turma: titular, auxiliares autorizados e substituto em vigência. */
    public List<Usuario> docentesDaTurma(SalaAula sala) {
        var lista = new ArrayList<Usuario>();
        if (sala.getTitular() != null) lista.add(sala.getTitular());
        if (!sala.getLeitoresAcervo().isEmpty()) lista.addAll(usuarios.findAllById(sala.getLeitoresAcervo()));
        if (sala.getSubstitutos() != null) {
            var hoje = LocalDate.now();
            sala.getSubstitutos().stream().filter(s -> s.emVigencia(hoje)).forEach(lista::add);
        }
        return ativos(lista);
    }

    public List<Usuario> responsaveisDaTurma(SalaAula sala) {
        return ativos(usuarios.findDestinatariosDaTurma(sala.getId()));
    }

    private static List<Usuario> ativos(List<? extends Usuario> lista) {
        var unicos = new LinkedHashMap<Long, Usuario>();
        lista.stream().filter(u -> u.getStatus() == StatusUsuario.ATIVO).forEach(u -> unicos.putIfAbsent(u.getId(), u));
        return List.copyOf(unicos.values());
    }
}
