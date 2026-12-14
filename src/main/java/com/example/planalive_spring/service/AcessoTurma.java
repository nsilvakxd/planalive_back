package com.example.planalive_spring.service;

import com.example.planalive_spring.model.AuxiliarDocente;
import com.example.planalive_spring.model.SalaAula;
import com.example.planalive_spring.model.SubstitutoDocente;
import com.example.planalive_spring.model.Usuario;
import com.example.planalive_spring.repository.SalaAulaRepository;
import com.example.planalive_spring.security.PerfilMapper;
import com.example.planalive_spring.security.PerfilUsuario;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class AcessoTurma {
    private final SalaAulaRepository salas;

    public AcessoTurma(SalaAulaRepository salas) {
        this.salas = salas;
    }

    public List<SalaAula> listar(Usuario usuario) {
        return switch (PerfilMapper.perfil(usuario)) {
            case ADMIN -> salas.findAllByOrderByNomeAsc();
            case RESPONSAVEL -> salas.findSalasDoResponsavel(usuario.getId());
            default -> salas.findAllByOrderByNomeAsc().stream()
                    .filter(sala -> podeAcessar(usuario, sala)).toList();
        };
    }

    public boolean auxiliarDoTitular(Usuario usuario, com.example.planalive_spring.model.PlanoDeAula plano) {
        var sala = plano.getSalaAula();
        return usuario instanceof AuxiliarDocente && sala != null && sala.getTitular() != null
                && sala.getTitular().getId().equals(plano.getAutor().getId())
                && sala.getLeitoresAcervo().contains(usuario.getId())
                && (plano.isCompartilhado() || plano.getStatus() == com.example.planalive_spring.model.enums.StatusPlano.PUBLICADO);
    }

    public boolean podeLerAcervo(Usuario usuario, SalaAula sala) {
        return sala != null && (podePublicar(usuario, sala)
                || usuario instanceof AuxiliarDocente && sala.getLeitoresAcervo().contains(usuario.getId()));
    }

    public List<Long> acervos(Usuario usuario) {
        return salas.findAllByOrderByNomeAsc().stream()
                .filter(sala -> podeLerAcervo(usuario, sala)).map(SalaAula::getId).toList();
    }

    public boolean podeAcessar(Usuario usuario, SalaAula sala) {
        return PerfilMapper.perfil(usuario) == PerfilUsuario.ADMIN
                || podePublicar(usuario, sala)
                || usuario instanceof AuxiliarDocente auxiliar && (mesmaSala(auxiliar.getSalaAula(), sala)
                    || sala.getLeitoresAcervo().contains(usuario.getId()));
    }

    public boolean podePublicar(Usuario usuario, SalaAula sala) {
        if (sala.getTitular() != null && usuario.getId().equals(sala.getTitular().getId())) return true;
        if (!(usuario instanceof SubstitutoDocente substituto) || !mesmaSala(substituto.getSalaAula(), sala)) {
            return false;
        }
        return substituto.emVigencia(LocalDate.now());
    }

    private boolean mesmaSala(SalaAula vinculada, SalaAula sala) {
        return vinculada != null && vinculada.getId().equals(sala.getId());
    }
}
