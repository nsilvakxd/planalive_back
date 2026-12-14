package com.example.planalive_spring.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Table(name = "auxiliares")
@Data
@EqualsAndHashCode(callSuper = true)
public class AuxiliarDocente extends Docente {
    @ManyToOne
    @JoinColumn(name = "sala_aula_id")
    private SalaAula salaAula;
}
