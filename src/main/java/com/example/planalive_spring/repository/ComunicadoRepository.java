package com.example.planalive_spring.repository;
import com.example.planalive_spring.model.Comunicado;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface ComunicadoRepository extends JpaRepository<Comunicado, Long> {
    List<Comunicado> findByExcluidoEmIsNullOrderByDataEnvioDesc();
    List<Comunicado> findBySalaAula_IdInAndExcluidoEmIsNullOrderByDataEnvioDesc(List<Long> ids);
    Optional<Comunicado> findByIdAndExcluidoEmIsNull(Long id);
}
