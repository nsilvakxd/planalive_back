package com.example.planalive_spring.dto;

import com.example.planalive_spring.model.PlanoDeAula;

import java.time.LocalDateTime;
import java.util.List;

public record PlanoDeAulaResposta(
        Long id, String title, String objective, String methodology, String className,
        String subject, String theme, String teachers, String auxiliaries, String school,
        String planningPeriod, String status, LocalDateTime createdAt, List<String> bncc,
        List<BlocoPlanoResposta> blocks, Long salaAulaId, boolean bnccRevisao,
        List<String> bnccIgnoradas, java.util.Map<String,String> bnccContextos, Long bnccRevisaoId,
        long version, LocalDateTime updatedAt, String updatedBy) {
    public static PlanoDeAulaResposta de(PlanoDeAula plano) {
        var sala = plano.getSalaAula();
        var editor = plano.getAlteradoPor() != null ? plano.getAlteradoPor() : plano.getAutor();
        return new PlanoDeAulaResposta(plano.getId(), plano.getTitulo(), plano.getObjetivo(),
                plano.getMetodologia(), sala == null ? plano.getTurmaNome() : sala.getNome(), plano.getComponenteCurricular(),
                plano.getTema(), plano.getProfessores(), plano.getAuxiliares(), sala == null ? plano.getUnidadeEscolar() : sala.getUnidadeEscolar(),
                plano.getPeriodoPlanejamento(),
                plano.getStatus() == null ? "RASCUNHO" : plano.getStatus().name(), plano.getDataCriacao(), new java.util.ArrayList<>(plano.getCodigosBNCC()),
                plano.getBlocos().stream().map(BlocoPlanoResposta::de).toList(),
                sala == null ? null : sala.getId(), Boolean.TRUE.equals(plano.bnccRevisao),
                List.copyOf(plano.bnccIgnoradas), java.util.Map.copyOf(plano.bnccContextos), plano.bnccRevisaoId,
                plano.getVersao(),
                plano.getAlteradoEm() != null ? plano.getAlteradoEm() : plano.getDataCriacao(),
                editor == null ? null : editor.getNome());
    }
}
