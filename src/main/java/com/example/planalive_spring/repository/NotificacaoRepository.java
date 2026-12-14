package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {
    /** Avisos do sino. Comunicados ficam no mural, onde o destinatário confirma a leitura. */
    List<Notificacao> findTop30ByUsuarioIdAndTipoNotOrderByCriadaEmDescIdDesc(Long usuarioId, String tipo);
    long countByUsuarioIdAndTipoNotAndLidaEmIsNull(Long usuarioId, String tipo);
    Optional<Notificacao> findByIdAndUsuarioId(Long id, Long usuarioId);

    /** Idempotente: uma nova tentativa do mesmo evento não duplica a notificação do destinatário. */
    @Modifying
    @Query(value = """
            insert into notificacoes (evento_id, usuario_id, tipo, titulo, mensagem, turma_id, referencia_id, criada_em,
                                      email_status, email_tentativas, email_proxima_tentativa)
            values (:evento, :usuario, :tipo, :titulo, :mensagem, :turma, :referencia, :agora,
                    :email, 0, :emailEm)
            on conflict on constraint uk_notificacao_evento_usuario do nothing
            """, nativeQuery = true)
    int entregar(@Param("evento") Long evento, @Param("usuario") Long usuario, @Param("tipo") String tipo,
                 @Param("titulo") String titulo, @Param("mensagem") String mensagem, @Param("turma") Long turma,
                 @Param("referencia") Long referencia, @Param("agora") LocalDateTime agora,
                 @Param("email") String email, @Param("emailEm") LocalDateTime emailEm);

    @Modifying
    @Query("update Notificacao n set n.lidaEm = :agora where n.usuarioId = :usuario and n.lidaEm is null and n.tipo <> 'COMUNICADO'")
    int marcarTodas(@Param("usuario") Long usuario, @Param("agora") LocalDateTime agora);

    @Modifying
    @Query("""
            update Notificacao n set n.lidaEm = :agora where n.usuarioId = :usuario and n.lidaEm is null
            and n.tipo = 'COMUNICADO' and n.referenciaId in :comunicados
            """)
    int marcarComunicados(@Param("usuario") Long usuario, @Param("comunicados") Collection<Long> comunicados,
                          @Param("agora") LocalDateTime agora);

    @Modifying
    @Query("delete from Notificacao n where n.tipo = 'COMUNICADO' and n.referenciaId = :comunicado")
    void removerDoComunicado(@Param("comunicado") Long comunicado);

    @Query("""
            select n.id from Notificacao n
            where n.emailStatus = 'PENDENTE' and n.emailProximaTentativa <= :agora order by n.id
            """)
    List<Long> emailsProntos(@Param("agora") LocalDateTime agora, org.springframework.data.domain.Pageable lote);

    @Query(value = "select * from notificacoes where id = :id and email_status = 'PENDENTE' for update skip locked",
            nativeQuery = true)
    Optional<Notificacao> reservarEmail(@Param("id") Long id);

    long countByEmailStatus(String status);
    List<Notificacao> findTop20ByEmailStatusOrderByIdDesc(String status);

    @Modifying
    @Query("delete from Notificacao n where n.usuarioId = :usuario")
    void removerDoUsuario(@Param("usuario") Long usuario);
}
