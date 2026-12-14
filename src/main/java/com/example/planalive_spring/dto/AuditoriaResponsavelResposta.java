package com.example.planalive_spring.dto;

import com.example.planalive_spring.model.AuditoriaVinculoResponsavel;
import java.time.LocalDateTime;

public record AuditoriaResponsavelResposta(Long id, String responsavel, String turma, String aluno, String operador, LocalDateTime quando, String acao) {
    public static AuditoriaResponsavelResposta de(AuditoriaVinculoResponsavel e) {
        return new AuditoriaResponsavelResposta(e.getId(), e.getResponsavelNome(), e.getTurmaNome(), e.getAlunoNome(), e.getOperadorEmail(), e.getCriadoEm(), e.getAcao());
    }
}
