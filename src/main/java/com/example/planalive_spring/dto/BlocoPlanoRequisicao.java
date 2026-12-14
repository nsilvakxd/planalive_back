package com.example.planalive_spring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

import java.util.List;

public record BlocoPlanoRequisicao(
        String id,
        @NotBlank String type,
        String title,
        String value,
        String time,
        String dayDate,
        String image,
        String imageAlign,
        Long mediaId,
        @Min(25) @Max(100) Integer imageWidth,
        Integer rows,
        Integer cols,
        List<String> items) {
}
