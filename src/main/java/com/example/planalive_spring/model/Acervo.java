package com.example.planalive_spring.model;

import com.example.planalive_spring.model.enums.TipoAcervo;
import jakarta.persistence.*;
import lombok.Data;
import java.util.List;

@Entity
@Table(name = "acervos")
@Data
public class Acervo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private TipoAcervo tipo;

    @OneToMany(mappedBy = "acervo", cascade = CascadeType.ALL)
    private List<PlanoDeAula> planosDeAula;
}
