package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.SalaAula;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalaAulaRepository extends JpaRepository<SalaAula, Long> {
    java.util.List<SalaAula> findAllByOrderByNomeAsc();
    boolean existsByNomeIgnoreCase(String nome);
    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
    java.util.List<SalaAula> findAllByTitular_Id(Long id);

    @org.springframework.data.jpa.repository.Modifying
    @Query(value = "delete from salas_aula where id = :id", nativeQuery = true)
    void excluirSemCascata(@Param("id") Long id);

    @Query(value = "select id from salas_aula where id = :id for update", nativeQuery = true)
    java.util.Optional<Long> bloquearParaVinculo(@Param("id") Long id);

    @Query("""
            select s from SalaAula s
            where exists (select r.id from SalaAula t join t.responsaveis r
                          where t = s and r.id = :id)
               or exists (select v.id from VinculoResponsavelTurma v
                          where v.turma = s and v.responsavel.id = :id)
            order by s.nome
            """)
    java.util.List<SalaAula> findSalasDoResponsavel(@Param("id") Long id);
}
