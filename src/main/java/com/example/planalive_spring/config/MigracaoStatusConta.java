package com.example.planalive_spring.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MigracaoStatusConta implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public MigracaoStatusConta(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // O ddl-auto=update não amplia os CHECKs de enum existentes no PostgreSQL.
        atualizar("usuarios", "status");
        atualizar("auditoria_status_usuarios", "anterior");
        atualizar("auditoria_status_usuarios", "atual");
    }

    private void atualizar(String tabela, String coluna) {
        String nome = tabela + "_" + coluna + "_check";
        var checks = jdbc.queryForList("""
                select pg_get_constraintdef(oid) from pg_constraint
                where conrelid = to_regclass(?) and conname = ? and contype = 'c'
                """, String.class, tabela, nome);
        for (String check : checks) {
            String forma = check.replace("::text[]", "")
                    .replace("::character varying", "").replace("::text", "")
                    .replaceAll("[()\\s]", "").replace("NOTVALID", "");
            if (!forma.equals("CHECK" + coluna + "=ANYARRAY['ATIVO','INATIVO']")
                    && !forma.equals("CHECK" + coluna + "=ANYARRAY['INATIVO','ATIVO']")
                    && !forma.equals("CHECK" + coluna + "=ANYARRAY['ATIVO','INATIVO','SUSPENSO']")) continue;
            jdbc.execute("alter table " + tabela + " drop constraint " + nome
                    + ", add constraint " + nome + " check (" + coluna + " in ('ATIVO','INATIVO','SUSPENSO','EXCLUIDO'))");
        }
    }
}
