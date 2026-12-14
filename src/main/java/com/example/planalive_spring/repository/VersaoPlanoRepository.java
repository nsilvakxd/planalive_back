package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.VersaoPlano;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VersaoPlanoRepository extends JpaRepository<VersaoPlano, Long> {
    List<VersaoPlano> findByPlanoIdOrderByNumeroDesc(Long planoId);

    Optional<VersaoPlano> findByPlanoIdAndNumero(Long planoId, long numero);

    boolean existsByPlanoIdAndNumero(Long planoId, long numero);
}
