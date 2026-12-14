package com.example.planalive_spring.model;

import com.example.planalive_spring.model.enums.StatusUsuario;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@lombok.Getter
@Table(name = "auditoria_status_usuarios")
public class AuditoriaStatusUsuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long usuarioId;
    @Enumerated(EnumType.STRING)
    private StatusUsuario anterior;
    @Enumerated(EnumType.STRING)
    private StatusUsuario atual;
    private String operador;
    private Instant ocorridoEm;

    protected AuditoriaStatusUsuario() {}

    public AuditoriaStatusUsuario(Long usuarioId, StatusUsuario anterior, StatusUsuario atual, String operador) {
        this.usuarioId = usuarioId;
        this.anterior = anterior;
        this.atual = atual;
        this.operador = operador;
        this.ocorridoEm = Instant.now();
    }
}
