package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.PlanoDeAula;
import com.example.planalive_spring.model.enums.StatusPlano;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlanoDeAulaRepository extends JpaRepository<PlanoDeAula, Long> {
    List<PlanoDeAula> findByAutor_IdAndExcluidoEmIsNullOrderByDataCriacaoDesc(Long autorId);

    List<PlanoDeAula> findBySalaAula_IdAndExcluidoEmIsNull(Long salaId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<PlanoDeAula> findByIdAndExcluidoEmIsNull(Long id);

    @org.springframework.data.jpa.repository.Query("""
        select p from PlanoDeAula p where p.excluidoEm is null and p.salaAula.id in :ids
        and (p.compartilhado = true or (:auxiliar = true and p.status = com.example.planalive_spring.model.enums.StatusPlano.PUBLICADO
            and p.salaAula.titular.id = p.autor.id)) order by p.dataCriacao desc
        """)
    List<PlanoDeAula> acervo(List<Long> ids, boolean auxiliar);

    Optional<PlanoDeAula> findByIdAndAutor_IdAndExcluidoEmIsNull(Long id, Long autorId);

    List<PlanoDeAula> findBySalaAula_IdInAndStatusAndExcluidoEmIsNullOrderByDataCriacaoDesc(
            List<Long> turmaIds, StatusPlano status);
}
