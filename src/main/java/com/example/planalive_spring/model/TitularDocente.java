package com.example.planalive_spring.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Table(name = "titulares")
@Data
@EqualsAndHashCode(callSuper = true)
public class TitularDocente extends Docente {
    // Consulte as turmas por titular no repositório de salas.
}
