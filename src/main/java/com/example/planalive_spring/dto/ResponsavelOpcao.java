package com.example.planalive_spring.dto;

import com.example.planalive_spring.model.Responsavel;
import java.util.List;

public record ResponsavelOpcao(Long id, String nome, String email, String status, List<SalaAulaOpcao> turmas, List<Vinculo> vinculos) {
    public record Vinculo(Long id, Long turmaId, String turma, String aluno) {}
    public static ResponsavelOpcao de(Responsavel responsavel) {
        return de(responsavel, null);
    }
    public static ResponsavelOpcao de(Responsavel responsavel, List<Long> turmasPermitidas) {
        return new ResponsavelOpcao(responsavel.getId(), responsavel.getNome(), responsavel.getEmail(),
                responsavel.getStatus() == null ? "INATIVO" : responsavel.getStatus().name(),
                responsavel.getSalasAcompanhadas().stream()
                        .filter(sala -> turmasPermitidas == null || turmasPermitidas.contains(sala.getId()))
                        .map(SalaAulaOpcao::de).toList(),
                responsavel.getVinculosTurma().stream()
                        .filter(v -> turmasPermitidas == null || turmasPermitidas.contains(v.getTurma().getId()))
                        .map(v -> new Vinculo(v.getId(), v.getTurma().getId(), v.getTurma().getNome(), v.getAlunoNome())).toList());
    }
}
