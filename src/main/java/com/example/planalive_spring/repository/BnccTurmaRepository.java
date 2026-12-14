package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.BnccTurma;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BnccTurmaRepository extends JpaRepository<BnccTurma,Long> {
    List<BnccTurma> findBySala_IdOrderByCodigo(Long salaId);
}
