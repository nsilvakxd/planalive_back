package com.example.planalive_spring.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

@Entity
@Table(name = "substitutos")
@Data
@EqualsAndHashCode(callSuper = true)
public class SubstitutoDocente extends Docente {
    private LocalDate dataInicioVigencia;
    private LocalDate dataFimVigencia;

    @ManyToOne
    @JoinColumn(name = "sala_aula_id")
    private SalaAula salaAula;

    public boolean emVigencia(LocalDate data) {
        return dataInicioVigencia != null && dataFimVigencia != null
                && !data.isBefore(dataInicioVigencia) && !data.isAfter(dataFimVigencia);
    }
}
