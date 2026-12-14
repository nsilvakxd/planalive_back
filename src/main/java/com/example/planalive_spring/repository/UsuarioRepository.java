package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.Usuario;
import com.example.planalive_spring.model.Responsavel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmailIgnoreCase(String email);

    @Query("select u.id from Usuario u where lower(u.email)=lower(:email)")
    Optional<Long> idPorEmail(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<Usuario> findAllByOrderByNomeAsc();

    @Query(value = "select id from usuarios where id = :id for update", nativeQuery = true)
    Optional<Long> bloquearParaAtualizacao(@Param("id") Long id);

    @Query("""
            select r from Responsavel r where
                exists (select s.id from SalaAula s join s.responsaveis associado
                        where s.id = :turma and associado = r)
                or exists (select v.id from VinculoResponsavelTurma v
                           where v.turma.id = :turma and v.responsavel = r)
            order by r.nome
            """)
    List<Responsavel> findDestinatariosDaTurma(@Param("turma") Long turma);
}
