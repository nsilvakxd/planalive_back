package com.example.planalive_spring.model.enums;

public enum StatusUsuario {
    ATIVO,
    INATIVO,
    SUSPENSO,
    /** Exclusão lógica (RNF.008): a conta some das listagens, mas o registro e o histórico permanecem. */
    EXCLUIDO
}
