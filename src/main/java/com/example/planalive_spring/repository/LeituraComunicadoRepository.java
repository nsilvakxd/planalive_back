package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.LeituraComunicado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface LeituraComunicadoRepository extends JpaRepository<LeituraComunicado, Long> {
    @Modifying
    @Query(value = """
            insert into comunicados_leituras (comunicado_id, usuario_id, lido_em) values (:comunicado, :usuario, :agora)
            on conflict on constraint uk_leitura_comunicado_usuario do nothing
            """, nativeQuery = true)
    int registrar(@Param("comunicado") Long comunicado, @Param("usuario") Long usuario,
                  @Param("agora") LocalDateTime agora);

    @Query("select l.comunicadoId from LeituraComunicado l where l.usuarioId = :usuario")
    Set<Long> lidosPor(@Param("usuario") Long usuario);

    List<LeituraComunicado> findByComunicadoIdIn(Collection<Long> comunicados);

    @Modifying
    @Query("delete from LeituraComunicado l where l.usuarioId = :usuario")
    void removerDoUsuario(@Param("usuario") Long usuario);
}
