package com.example.planalive_spring.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record VincularResponsavelRequisicao(@NotBlank @Size(max = 255) String aluno) {}
