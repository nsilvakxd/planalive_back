package com.example.planalive_spring.repository;

import com.example.planalive_spring.model.Midia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface MidiaRepository extends JpaRepository<Midia, Long> {
    interface Item {
        Long getId();
        String getNome();
    }

    Optional<Midia> findByIdAndProprietario_Id(Long id, Long proprietario);
    Optional<Item> findByProprietario_IdAndArquivo_Hash(Long proprietario, String hash);

    @Query("""
        select m.id as id, m.nome as nome from Midia m
        where m.proprietario.id = :proprietario and m.arquivo is not null
        and (:termo = '' or locate(:termo, lower(m.nome)) > 0)
        order by m.id desc
        """)
    List<Item> listar(Long proprietario, String termo, Pageable pagina);

    @Modifying
    @Query(value = """
        insert into arquivos_imagem (hash, tipo, conteudo) values (:hash, :tipo, :bytes)
        on conflict (hash) do nothing
        """, nativeQuery = true)
    void inserirArquivo(String hash, String tipo, byte[] bytes);

    @Modifying
    @Query(value = """
        insert into midias (proprietario_id, arquivo_hash, hash_arquivo, nome, tipo)
        values (:proprietario, :hash, :hash, :nome, :tipo)
        on conflict (proprietario_id, arquivo_hash) do nothing
        """, nativeQuery = true)
    void registrar(Long proprietario, String hash, String nome, String tipo);

    @Query("""
        select count(b) > 0 from BlocoPlanoAula b
        where b.midia.id = :id and b.planoDeAula.excluidoEm is null
        and b.planoDeAula.status = com.example.planalive_spring.model.enums.StatusPlano.PUBLICADO
        and b.planoDeAula.salaAula.id in :turmas
        """)
    boolean disponivelAoResponsavel(Long id, List<Long> turmas);

    @Query("""
        select count(b) > 0 from BlocoPlanoAula b
        where b.midia.id = :id and b.planoDeAula.excluidoEm is null
        and b.planoDeAula.salaAula.id in :turmas
        and (b.planoDeAula.compartilhado = true or (:auxiliar = true
            and b.planoDeAula.status = com.example.planalive_spring.model.enums.StatusPlano.PUBLICADO
            and b.planoDeAula.salaAula.titular.id = b.planoDeAula.autor.id))
        """)
    boolean disponivelNoAcervo(Long id, List<Long> turmas, boolean auxiliar);
}
