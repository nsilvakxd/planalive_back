package com.example.planalive_spring.security;

import com.example.planalive_spring.model.Usuario;
import com.example.planalive_spring.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import com.example.planalive_spring.model.enums.StatusUsuario;
import com.example.planalive_spring.model.SubstitutoDocente;
import java.time.LocalDate;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;
import java.util.Base64;
import java.security.SecureRandom;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Configuration
public class ConfiguracaoSeguranca {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UsuarioRepository usuarios) {
        return email -> {
            Usuario usuario = usuarios.findByEmailIgnoreCase(email)
                    .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas."));
            if (!contaDisponivel(usuario)) {
                throw new UsernameNotFoundException("Conta inativa.");
            }
            return User.withUsername(usuario.getEmail())
                    .password(usuario.getSenhaHash())
                    .roles(PerfilMapper.perfil(usuario).name())
                    .build();
        };
    }

    @Bean
    SecretKey chaveJwt(@Value("${planalive.jwt.secret:}") String segredo) {
        byte[] bytes;
        if (segredo.isBlank()) {
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
        } else {
            bytes = Base64.getDecoder().decode(segredo);
            if (bytes.length < 32) throw new IllegalArgumentException("A chave JWT deve ter pelo menos 32 bytes.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey chaveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chaveJwt));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey chaveJwt) {
        return NimbusJwtDecoder.withSecretKey(chaveJwt).build();
    }

    @Bean
    @Order(1)
    SecurityFilterChain loginSecurity(HttpSecurity http) throws Exception {
        // O Flutter apresenta o erro. O desafio Basic abriria o diálogo nativo do navegador.
        var recusar = new org.springframework.security.web.authentication.HttpStatusEntryPoint(
                org.springframework.http.HttpStatus.UNAUTHORIZED);
        return http
                .securityMatcher("/api/auth/login")
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(basic -> basic.authenticationEntryPoint(recusar))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(recusar))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .anyRequest().authenticated())
                .build();
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, UsuarioRepository usuarios) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(token -> {
                    try {
                        var usuario = usuarios.findByEmailIgnoreCase(token.getSubject())
                                .orElseThrow(() -> new UsernameNotFoundException("Conta indisponível."));
                        if (!contaDisponivel(usuario)
                                || !(token.getClaims().get("uid") instanceof Number uid)
                                || uid.longValue() != usuario.getId()
                                || !(token.getClaims().get("sessao") instanceof Number sessao)
                                || sessao.longValue() != usuario.getVersaoSessao()) {
                            throw new UsernameNotFoundException("Conta indisponível.");
                        }
                        var roles = List.of(new SimpleGrantedAuthority("ROLE_" + PerfilMapper.perfil(usuario).name()));
                        return new JwtAuthenticationToken(token, roles, usuario.getEmail());
                    } catch (UsernameNotFoundException ex) {
                        throw new org.springframework.security.oauth2.server.resource.InvalidBearerTokenException("Conta indisponível.", ex);
                    }
                })))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/recuperacao/solicitar",
                                "/api/auth/recuperacao/validar","/api/auth/recuperacao/redefinir").permitAll()
                        .requestMatchers(HttpMethod.GET, "/healthz", "/", "/index.html", "/main.dart.js",
                                "/flutter_bootstrap.js","/flutter.js","/flutter_service_worker.js",
                                "/manifest.json","/favicon.png","/version.json","/assets/**","/icons/**","/canvaskit/**",
                                // pdf.js local da prévia A4 (web/vendor/pdfjs/LEIAME.md)
                                "/vendor/pdfjs/pdf.min.mjs","/vendor/pdfjs/pdf.worker.min.mjs").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/admin/users/responsaveis/*",
                                "/api/admin/users/turmas/*/responsaveis").hasAnyRole(
                                "ADMIN", "DOCENTE_TITULAR", "DOCENTE_AUXILIAR", "DOCENTE_SUBSTITUTO")
                        .requestMatchers(HttpMethod.PUT, "/api/admin/users/responsaveis/*").hasAnyRole(
                                "ADMIN", "DOCENTE_TITULAR", "DOCENTE_AUXILIAR", "DOCENTE_SUBSTITUTO")
                        .requestMatchers("/api/admin/users/responsaveis", "/api/admin/users/responsaveis/*/turmas/*",
                                "/api/admin/users/responsaveis/*/turmas/*/vinculos/*",
                                "/api/admin/users/auditoria-responsaveis").hasAnyRole(
                                "ADMIN", "DOCENTE_TITULAR", "DOCENTE_AUXILIAR", "DOCENTE_SUBSTITUTO")
                        .requestMatchers("/api/admin/**").hasRole(PerfilUsuario.ADMIN.name())
                        .anyRequest().authenticated())
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${planalive.cors.origins:http://localhost:[*],http://127.0.0.1:[*]}") List<String> origens) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setExposedHeaders(List.of("X-Link-Remaining-Ms"));
        configuration.setAllowedOriginPatterns(origens.stream().map(String::trim).toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private boolean contaDisponivel(Usuario usuario) {
        return usuario.getStatus() == StatusUsuario.ATIVO
                && (!(usuario instanceof SubstitutoDocente substituto)
                    || substituto.emVigencia(LocalDate.now()));
    }
}
