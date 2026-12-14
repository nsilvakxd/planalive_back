package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.EventoNotificacao;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EventoNotificacaoRepository extends JpaRepository<EventoNotificacao, Long> {
    @Query("""
            select e.id from EventoNotificacao e
            where e.status = 'PENDENTE' and e.proximaTentativa <= :agora order by e.id
            """)
    List<Long> prontos(@Param("agora") LocalDateTime agora, Pageable lote);

    /** Reserva o evento; outra instância do servidor ignora a linha já reservada em vez de esperar. */
    @Query(value = "select * from notificacoes_fila where id = :id and status = 'PENDENTE' for update skip locked",
            nativeQuery = true)
    Optional<EventoNotificacao> reservar(@Param("id") Long id);

    long countByStatus(String status);
    List<EventoNotificacao> findTop20ByStatusOrderByIdDesc(String status);
}
