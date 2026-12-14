package com.example.planalive_spring.service;

import java.time.LocalDateTime;

/** O plano foi salvo por outra pessoa depois que o editor foi aberto. */
public class ConflitoVersaoPlano extends RuntimeException {
    private final long versaoAtual;
    private final String alteradoPor;
    private final LocalDateTime alteradoEm;

    public ConflitoVersaoPlano(long versaoAtual, String alteradoPor, LocalDateTime alteradoEm) {
        super("O plano foi alterado por outra pessoa.");
        this.versaoAtual = versaoAtual;
        this.alteradoPor = alteradoPor;
        this.alteradoEm = alteradoEm;
    }

    public long getVersaoAtual() { return versaoAtual; }
    public String getAlteradoPor() { return alteradoPor; }
    public LocalDateTime getAlteradoEm() { return alteradoEm; }
}
