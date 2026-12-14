package com.example.planalive_spring.security;

import com.example.planalive_spring.model.*;

public final class PerfilMapper {
    private PerfilMapper() {}

    public static PerfilUsuario perfil(Usuario usuario) {
        usuario = org.hibernate.Hibernate.unproxy(usuario, Usuario.class);
        if (usuario instanceof Administrador) return PerfilUsuario.ADMIN;
        if (usuario instanceof TitularDocente) return PerfilUsuario.DOCENTE_TITULAR;
        if (usuario instanceof AuxiliarDocente) return PerfilUsuario.DOCENTE_AUXILIAR;
        if (usuario instanceof SubstitutoDocente) return PerfilUsuario.DOCENTE_SUBSTITUTO;
        if (usuario instanceof Responsavel) return PerfilUsuario.RESPONSAVEL;
        throw new IllegalArgumentException("Tipo de usuário sem perfil reconhecido.");
    }
}
