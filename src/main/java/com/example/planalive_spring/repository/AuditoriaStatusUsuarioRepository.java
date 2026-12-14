package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.AuditoriaStatusUsuario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaStatusUsuarioRepository extends JpaRepository<AuditoriaStatusUsuario, Long> {
    java.util.List<AuditoriaStatusUsuario> findByUsuarioIdOrderByOcorridoEmDescIdDesc(Long usuarioId);
}
