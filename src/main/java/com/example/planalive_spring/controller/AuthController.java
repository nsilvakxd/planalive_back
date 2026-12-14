package com.example.planalive_spring.controller;

import com.example.planalive_spring.dto.UsuarioResposta;
import com.example.planalive_spring.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.time.Instant;
import java.time.Duration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UsuarioRepository usuarios;
    private final JwtEncoder tokens;
    public record LoginResposta(@JsonUnwrapped UsuarioResposta usuario, String token) {}

    public AuthController(UsuarioRepository usuarios, JwtEncoder tokens) {
        this.usuarios = usuarios;
        this.tokens = tokens;
    }

    @PostMapping("/login")
    public LoginResposta login(Authentication authentication) {
        var conta = usuarios.findByEmailIgnoreCase(authentication.getName())
                .filter(u -> u.getStatus() == com.example.planalive_spring.model.enums.StatusUsuario.ATIVO)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED));
        var usuario = UsuarioResposta.de(conta);
        var agora = Instant.now();
        var claims = JwtClaimsSet.builder().subject(authentication.getName())
                .claim("uid", usuario.id())
                .claim("sessao", conta.getVersaoSessao())
                .issuedAt(agora).expiresAt(agora.plus(Duration.ofHours(8))).build();
        var token = tokens.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        return new LoginResposta(usuario, token.getTokenValue());
    }

    @GetMapping("/me")
    public UsuarioResposta me(Authentication authentication) {
        return usuarios.findByEmailIgnoreCase(authentication.getName())
                .map(UsuarioResposta::de)
                .orElseThrow();
    }
}
