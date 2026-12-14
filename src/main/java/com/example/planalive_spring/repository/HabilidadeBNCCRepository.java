package com.example.planalive_spring.repository;
import com.example.planalive_spring.model.HabilidadeBNCC;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
public interface HabilidadeBNCCRepository extends JpaRepository<HabilidadeBNCC, Long> {
    Optional<HabilidadeBNCC> findByCodigoIgnoreCase(String codigo);

    @Query("""
        select h from HabilidadeBNCC h
        where (h.origem is null or h.origem in ('MEC','LOCAL') or h.docente.id = :usuario)
          and (:termo = '' or locate(:termo, lower(h.codigo)) > 0
                          or locate(:termo, lower(h.descricao)) > 0)
        order by case when lower(h.codigo) = :termo then 0 else 1 end, h.codigo
        """)
    List<HabilidadeBNCC> pesquisar(@Param("usuario") Long usuario, @Param("termo") String termo, Pageable pagina);
}
