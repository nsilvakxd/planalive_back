package com.example.planalive_spring.model;

import com.example.planalive_spring.security.PerfilMapper;
import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name="atividades_docentes")
public class AtividadeDocente {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
    public Instant instante;
    public Long autorId;
    public String autor;
    public String perfil;
    public Long turmaId;
    public String turma;
    public String acao;
    public Long destinoId;
    @Column(columnDefinition="text")
    public String destino;

    protected AtividadeDocente() {}

    // Instantâneo sem chaves estrangeiras para preservar o histórico após renomeação ou exclusão.
    public AtividadeDocente(Usuario operador, SalaAula sala, String acao, Long destinoId, String destino) {
        instante = Instant.now();
        autorId = operador.getId();
        autor = operador.getNome();
        perfil = PerfilMapper.perfil(operador).name();
        turmaId = sala == null ? null : sala.getId();
        turma = sala == null ? null : sala.getNome();
        this.acao = acao;
        this.destinoId = destinoId;
        this.destino = destino;
    }
}
