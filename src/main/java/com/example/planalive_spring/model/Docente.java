package com.example.planalive_spring.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.List;

@Entity
@Table(name = "docentes")
@Data
@EqualsAndHashCode(callSuper = true)
public abstract class Docente extends Usuario {
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "acervo_id")
    private Acervo acervoPessoal;

    @OneToMany(mappedBy = "docente")
    private List<Comunicado> comunicados;
}
