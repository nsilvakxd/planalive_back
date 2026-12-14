package com.example.planalive_spring.config;

import com.example.planalive_spring.model.AtividadeDocente;
import com.example.planalive_spring.model.PlanoDeAula;
import jakarta.persistence.EntityManager;
import java.time.ZoneId;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class HistoricoPlanosInicial implements ApplicationRunner {
    private final EntityManager em;
    public HistoricoPlanosInicial(EntityManager em) { this.em = em; }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!em.createQuery("select a.id from AtividadeDocente a",Long.class).setMaxResults(1).getResultList().isEmpty()) return;
        // O cadastro anterior comprova a criação, mas não o instante de publicação.
        var planos = em.createQuery("""
                select p from PlanoDeAula p join fetch p.autor left join fetch p.salaAula
                where p.dataCriacao is not null order by p.dataCriacao, p.id
                """, PlanoDeAula.class).getResultList();
        for (var plano : planos) {
            var evento = new AtividadeDocente(plano.getAutor(),plano.getSalaAula(),
                    "PLANO_ANTERIOR",plano.getId(),plano.getTitulo());
            evento.instante = plano.getDataCriacao().atZone(ZoneId.systemDefault()).toInstant();
            em.persist(evento);
        }
    }
}
