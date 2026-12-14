package com.example.planalive_spring.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record PlanoDeAulaRequisicao(
        @NotBlank String titulo,
        String objetivo,
        String metodologia,
        String turma,
        String componenteCurricular,
        String tema,
        String professores,
        String auxiliares,
        String unidadeEscolar,
        String periodoPlanejamento,
        @NotBlank String status,
        List<String> bncc,
        @Valid List<BlocoPlanoRequisicao> blocks,
        Long salaAulaId, List<String> bnccIgnoradas, Long bnccRevisaoId, boolean compartilhar,
        // Versão que o editor abriu; quando informada, o salvamento recusa sobrescrever uma mais nova.
        Long versao) {
}
