package com.example.planalive_spring.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Índices trigram da busca textual na BNCC (RNF.015). Atendem ao "contém" (LIKE '%termo%') em código e
 * descrição, que um índice B-tree comum não aproveita. Sem a extensão pg_trgm a busca continua funcionando,
 * apenas sem índice.
 */
@Component
public class IndiceBncc implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(IndiceBncc.class);
    private final JdbcTemplate jdbc;

    public IndiceBncc(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbc.execute("create extension if not exists pg_trgm");
            jdbc.execute("create index if not exists ix_bncc_descricao_trgm on habilidades_bncc "
                    + "using gin (lower(descricao) gin_trgm_ops)");
            jdbc.execute("create index if not exists ix_bncc_codigo_trgm on habilidades_bncc "
                    + "using gin (lower(codigo) gin_trgm_ops)");
        } catch (DataAccessException erro) {
            log.warn("Busca BNCC sem índice trigram: {}", erro.getMostSpecificCause().getMessage());
        }
    }
}
