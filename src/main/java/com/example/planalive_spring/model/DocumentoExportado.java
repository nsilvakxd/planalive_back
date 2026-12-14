package com.example.planalive_spring.model;

import com.example.planalive_spring.model.enums.FormatoDocumento;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "documentos_exportados")
@Data
public class DocumentoExportado {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private FormatoDocumento formato;

    private LocalDateTime dataGeracao;

    @ManyToOne
    @JoinColumn(name = "plano_aula_id")
    private PlanoDeAula planoDeAula;
}
