package com.example.planalive_spring.service;

import com.example.planalive_spring.model.*;
import com.example.planalive_spring.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(propagation=Propagation.MANDATORY)
public class RegistroAtividades {
    private final EntityManager em;
    private final UsuarioRepository usuarios;

    public RegistroAtividades(EntityManager em, UsuarioRepository usuarios) {
        this.em = em;
        this.usuarios = usuarios;
    }

    public void registrar(SalaAula turma, String acao, Long id, String destino) {
        var email = SecurityContextHolder.getContext().getAuthentication().getName();
        var autor = usuarios.findByEmailIgnoreCase(email).orElseThrow();
        em.persist(new AtividadeDocente(autor,turma,acao,id,destino));
    }

    public void plano(PlanoDeAula plano, String acao) {
        registrar(plano.getSalaAula(),acao,plano.getId(),plano.getTitulo());
    }
}
