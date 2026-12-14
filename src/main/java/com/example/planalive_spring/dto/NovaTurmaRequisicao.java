package com.example.planalive_spring.dto;

import com.example.planalive_spring.model.enums.StatusCicloVidaTurma;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record NovaTurmaRequisicao(@NotBlank String nome, String unidadeEscolar, @NotNull Long titularId,
                                 @NotNull LocalDate inicioLetivo, @NotNull LocalDate fimLetivo,
                                 StatusCicloVidaTurma statusCicloVida) {}
