package com.example.planalive_spring.model;

import jakarta.persistence.*;

@Entity
@Table(name="bncc_turma", uniqueConstraints=@UniqueConstraint(columnNames={"sala_id","codigo"}))
public class BnccTurma {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(optional=false) @JoinColumn(name="sala_id")
    public SalaAula sala;
    @Column(nullable=false)
    public String codigo;
    @Column(columnDefinition="text")
    public String contexto;
    public boolean verificado;
    @Version public long versao;
}
