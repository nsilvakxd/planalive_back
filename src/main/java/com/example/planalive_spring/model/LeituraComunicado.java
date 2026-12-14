package com.example.planalive_spring.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "comunicados_leituras",
        uniqueConstraints = @UniqueConstraint(name = "uk_leitura_comunicado_usuario", columnNames = {"comunicado_id", "usuario_id"}))
public class LeituraComunicado {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "comunicado_id", nullable = false)
    private Long comunicadoId;
    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;
    @Column(nullable = false)
    private LocalDateTime lidoEm;

    protected LeituraComunicado() {}

    public Long getComunicadoId() { return comunicadoId; }
    public Long getUsuarioId() { return usuarioId; }
    public LocalDateTime getLidoEm() { return lidoEm; }
}
