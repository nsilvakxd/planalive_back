package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.VinculoResponsavelTurma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface VinculoResponsavelTurmaRepository extends JpaRepository<VinculoResponsavelTurma, Long> {
    Optional<VinculoResponsavelTurma> findByResponsavel_IdAndTurma_IdAndAlunoNomeIgnoreCase(Long responsavelId, Long turmaId, String alunoNome);
    Optional<VinculoResponsavelTurma> findByIdAndResponsavel_IdAndTurma_Id(Long id, Long responsavelId, Long turmaId);
    List<VinculoResponsavelTurma> findByResponsavel_IdAndTurma_Id(Long responsavelId, Long turmaId);

    interface ContagemAlunos {
        Long getTurmaId();
        long getQuantidade();
    }

    @Query("""
            select v.turma.id as turmaId, count(distinct lower(trim(v.alunoNome))) as quantidade
            from VinculoResponsavelTurma v
            where v.turma.id in :turmas and trim(v.alunoNome) <> ''
            group by v.turma.id
            """)
    List<ContagemAlunos> contarAlunosPorTurma(@Param("turmas") List<Long> turmas);
}
