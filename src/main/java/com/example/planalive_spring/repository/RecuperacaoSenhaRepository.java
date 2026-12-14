package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.RecuperacaoSenha;
import org.springframework.data.jpa.repository.*;
import java.time.Instant;
import java.util.Optional;

public interface RecuperacaoSenhaRepository extends JpaRepository<RecuperacaoSenha, Long> {
    boolean existsByUsuario_IdAndCriadoEmAfter(Long id, Instant limite);
    @Query("select r.usuario.id from RecuperacaoSenha r where r.tokenHash=:hash")
    Optional<Long> conta(String hash);
    Optional<RecuperacaoSenha> findByTokenHash(String hash);

    @Modifying
    @Query("update RecuperacaoSenha r set r.revogadoEm=:agora,r.tokenHash=null where r.usuario.id=:id and r.tokenHash is not null")
    void revogar(Long id, Instant agora);
}
