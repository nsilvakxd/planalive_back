package com.example.planalive_spring.controller;

import com.example.planalive_spring.model.AtividadeDocente;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users/atividades")
public class RelatorioDocenteController {
    private final EntityManager em;

    public RelatorioDocenteController(EntityManager em) { this.em = em; }

    @GetMapping
    @Transactional(readOnly=true)
    public List<AtividadeDocente> listar(@RequestParam(required=false) Long antes) {
        return em.createQuery("select a from AtividadeDocente a where a.id < :antes order by a.id desc",
                AtividadeDocente.class)
                .setParameter("antes", antes == null ? Long.MAX_VALUE : antes)
                .setMaxResults(250).getResultList();
    }
}
