package com.example.planalive_spring.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.List;
import java.util.ArrayList;

@Entity
@Table(name = "responsaveis")
@Data
@EqualsAndHashCode(callSuper = true)
public class Responsavel extends Usuario {
    @ManyToMany(mappedBy = "responsaveis")
    private List<SalaAula> salasAcompanhadas = new ArrayList<>();

    @OneToMany(mappedBy = "responsavel")
    private List<VinculoResponsavelTurma> vinculosTurma = new ArrayList<>();
    public List<VinculoResponsavelTurma> getVinculosTurma() { return vinculosTurma; }
    public void setVinculosTurma(List<VinculoResponsavelTurma> vinculosTurma) { this.vinculosTurma = vinculosTurma; }

    public List<SalaAula> getSalasAcompanhadas() { return salasAcompanhadas; }
    public void setSalasAcompanhadas(List<SalaAula> salasAcompanhadas) { this.salasAcompanhadas = salasAcompanhadas; }
}
