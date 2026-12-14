package com.example.planalive_spring.dto;

import com.example.planalive_spring.model.SalaAula;
import java.time.LocalDate;

public record SalaAulaOpcao(Long id, String nome, String unidadeEscolar, String docenteTitular,
                           Long titularId, boolean podePublicar, String statusCicloVida,
                           LocalDate inicioLetivo, LocalDate fimLetivo, Long quantidadeAlunos) {
    public static SalaAulaOpcao de(SalaAula sala) {
        return de(sala, false, null);
    }

    public static SalaAulaOpcao de(SalaAula sala, boolean podePublicar, Long quantidadeAlunos) {
        var titular = sala.getTitular();
        return new SalaAulaOpcao(sala.getId(), sala.getNome(), sala.getUnidadeEscolar(),
                titular == null ? "" : titular.getNome(), titular == null ? null : titular.getId(),
                podePublicar, sala.getStatusCicloVida() == null ? null : sala.getStatusCicloVida().name(),
                sala.getInicioLetivo(), sala.getFimLetivo(), quantidadeAlunos);
    }
}
