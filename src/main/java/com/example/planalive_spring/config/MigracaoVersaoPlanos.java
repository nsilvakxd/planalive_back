package com.example.planalive_spring.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MigracaoVersaoPlanos implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public MigracaoVersaoPlanos(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Planos criados antes do controle de versão recebem o número 0 ao ganhar a coluna;
        // a numeração visível começa em 1, como nos planos novos.
        jdbc.update("update planos_aula set versao = 1 where versao = 0");
    }
}
