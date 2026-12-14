package com.example.planalive_spring.dto;

import com.example.planalive_spring.model.Usuario;
import com.example.planalive_spring.security.PerfilMapper;

public record UsuarioResposta(Long id, String nome, String email, String perfil, String status,
        java.time.LocalDate inicio, java.time.LocalDate fim, String turma) {
    public static UsuarioResposta de(Usuario usuario) {
        var sub = usuario instanceof com.example.planalive_spring.model.SubstitutoDocente s ? s : null;
        return new UsuarioResposta(
                usuario.getId(), usuario.getNome(), usuario.getEmail(),
                PerfilMapper.perfil(usuario).name(),
                usuario.getStatus() == null ? "INATIVO" : usuario.getStatus().name(),
                sub == null ? null : sub.getDataInicioVigencia(), sub == null ? null : sub.getDataFimVigencia(),
                sub == null || sub.getSalaAula() == null ? null : sub.getSalaAula().getNome());
    }
}
