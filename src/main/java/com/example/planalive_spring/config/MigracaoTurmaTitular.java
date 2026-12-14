package com.example.planalive_spring.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MigracaoTurmaTitular implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public MigracaoTurmaTitular(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Bancos criados quando a turma tinha @OneToOne com o titular guardam um UNIQUE
        // em titular_id; o ddl-auto=update não o remove e impede um titular com duas turmas.
        var restricoes = jdbc.queryForList("""
                select c.conname from pg_constraint c
                join pg_attribute a on a.attrelid = c.conrelid and a.attnum = c.conkey[1]
                where c.conrelid = to_regclass('salas_aula') and c.contype = 'u'
                  and array_length(c.conkey, 1) = 1 and a.attname = 'titular_id'
                """, String.class);
        for (String nome : restricoes) {
            jdbc.execute("alter table salas_aula drop constraint \"" + nome.replace("\"", "\"\"") + "\"");
        }
    }
}
