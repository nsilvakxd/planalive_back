package com.example.planalive_spring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record NovoUsuarioRequisicao(
        @NotBlank String nome,
        @NotBlank @EmailConta String email,
        @NotBlank @Size(min = 8, max = 100) String senha,
        @NotBlank String perfil,
        Long salaAulaId,
        LocalDate dataInicioVigencia,
        LocalDate dataFimVigencia) {}
