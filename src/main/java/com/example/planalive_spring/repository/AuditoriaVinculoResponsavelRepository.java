package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.AuditoriaVinculoResponsavel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaVinculoResponsavelRepository extends JpaRepository<AuditoriaVinculoResponsavel, Long> {
    java.util.List<AuditoriaVinculoResponsavel> findAllByOrderByCriadoEmDesc();
    java.util.List<AuditoriaVinculoResponsavel> findByTurmaIdInOrderByCriadoEmDesc(java.util.List<Long> turmas);
}
