package com.example.planalive_spring.dto;

import com.example.planalive_spring.model.BlocoPlanoAula;

import java.util.List;

public record BlocoPlanoResposta(
        Long id, String type, String title, String value, String time, String dayDate,
        String image, String imageAlign, Long mediaId, Integer imageWidth, Integer rows, Integer cols, List<String> items) {
    public static BlocoPlanoResposta de(BlocoPlanoAula bloco) {
        return new BlocoPlanoResposta(bloco.getId(), bloco.getTipo(), bloco.getTitulo(), bloco.getValor(),
                bloco.getHorario(), bloco.getDataDia(), bloco.getImagem(), bloco.getAlinhamentoImagem(),
                bloco.getMidia() == null ? null : bloco.getMidia().getId(), bloco.getLarguraImagem(), bloco.getLinhas(),
                bloco.getColunas(), new java.util.ArrayList<>(bloco.getItens()));
    }
}
