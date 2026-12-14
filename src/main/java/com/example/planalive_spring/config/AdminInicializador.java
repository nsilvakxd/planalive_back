package com.example.planalive_spring.config;

import com.example.planalive_spring.model.Administrador;
import com.example.planalive_spring.model.enums.StatusUsuario;
import com.example.planalive_spring.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class AdminInicializador implements ApplicationRunner {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final String nome;
    private final String email;
    private final String senha;

    public AdminInicializador(
            UsuarioRepository usuarios,
            PasswordEncoder passwordEncoder,
            @Value("${planalive.bootstrap-admin.name:}") String nome,
            @Value("${planalive.bootstrap-admin.email:}") String email,
            @Value("${planalive.bootstrap-admin.password:}") String senha) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (nome.isBlank() || email.isBlank() || senha.length() < 8) return;
        String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);
        if (usuarios.existsByEmailIgnoreCase(emailNormalizado)) return;

        Administrador admin = new Administrador();
        admin.setNome(nome.trim());
        admin.setEmail(emailNormalizado);
        admin.setSenhaHash(passwordEncoder.encode(senha));
        admin.setStatus(StatusUsuario.ATIVO);
        usuarios.save(admin);
    }
}
