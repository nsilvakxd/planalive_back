package com.example.planalive_spring.service;

import com.example.planalive_spring.model.*;
import com.example.planalive_spring.model.enums.StatusUsuario;
import com.example.planalive_spring.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;

@Service
public class RecuperacaoService {
    private final UsuarioRepository usuarios;
    private final RecuperacaoSenhaRepository pedidos;
    private final PasswordEncoder encoder;
    private final JavaMailSender mail;
    private final String url;
    private final String remetente;
    private final SecureRandom random = new SecureRandom();

    public RecuperacaoService(UsuarioRepository usuarios, RecuperacaoSenhaRepository pedidos,
            PasswordEncoder encoder, JavaMailSender mail,
            @Value("${planalive.recuperacao.url:}") String url,
            @Value("${planalive.recuperacao.remetente:PlanAlive <nao-responda@planalive.test>}") String remetente) {
        this.usuarios=usuarios;
        this.pedidos=pedidos;
        this.encoder=encoder;
        this.mail=mail;
        this.url=url;
        this.remetente=remetente;
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private boolean apta(Usuario conta) {
        return conta.getStatus()==StatusUsuario.ATIVO &&
                (!(conta instanceof SubstitutoDocente sub) || sub.emVigencia(LocalDate.now()));
    }

    @Transactional
    public void enviar(String email) {
        if (url.isBlank()) return;
        var conta = usuarios.idPorEmail(email).flatMap(usuarios::bloquearParaAtualizacao)
                .flatMap(usuarios::findById).filter(this::apta)
                .filter(u -> email.equalsIgnoreCase(u.getEmail())).orElse(null);
        if (conta==null) return;
        var agora=Instant.now();
        if (pedidos.existsByUsuario_IdAndCriadoEmAfter(conta.getId(),agora.minusSeconds(60))) return;
        byte[] bytes=new byte[32];
        random.nextBytes(bytes);
        String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        pedidos.revogar(conta.getId(),agora);
        pedidos.saveAndFlush(new RecuperacaoSenha(conta,hash(token),agora));
        String link=url+"/#/redefinir?token="+token;
        // Se o SMTP falhar, o rollback preserva o link anterior.
        mail.send(mime -> {
            var mensagem = new MimeMessageHelper(mime, true, StandardCharsets.UTF_8.name());
            mensagem.setFrom(remetente);
            mensagem.setTo(conta.getEmail());
            mensagem.setSubject("PlanAlive — Redefinição de senha");
            mensagem.setText("Abra o link para redefinir sua senha. Uso único, válido por 15 minutos.\n\n"
                    +link+"\n\nSe você não solicitou a alteração, ignore esta mensagem.",
                    """
                    <div style="font-family:Arial,sans-serif;color:#20243b;max-width:480px;margin:24px auto;padding:24px">
                    <strong style="color:#4f46e5">PLANALIVE</strong>
                    <h2>Redefina sua senha</h2>
                    <p>O link vale por 15 minutos e pode ser usado uma única vez.</p>
                    <p><a href="%s" target="_blank" rel="noreferrer" style="display:inline-block;padding:14px 24px;background:#4f46e5;color:white;border-radius:12px;text-decoration:none">Criar nova senha</a></p>
                    <p>Se você não solicitou a alteração, ignore esta mensagem.</p></div>
                    """.formatted(org.springframework.web.util.HtmlUtils.htmlEscape(link)));
        });
    }

    @Transactional
    public long redefinir(String token, String senha, String confirmacao, boolean verificar) {
        var invalido = new ResponseStatusException(HttpStatus.GONE);
        var digest=hash(token);
        var conta=pedidos.conta(digest).flatMap(usuarios::bloquearParaAtualizacao)
                .flatMap(usuarios::findById).filter(this::apta).orElseThrow(()->invalido);
        var pedido=pedidos.findByTokenHash(digest).filter(p->p.valido(conta,Instant.now()))
                .orElseThrow(()->invalido);
        if (verificar) return Math.max(0, pedido.getExpiraEm().toEpochMilli() - Instant.now().toEpochMilli());
        if (senha==null || senha.isBlank() || senha.length()<8 ||
                senha.getBytes(StandardCharsets.UTF_8).length>72 || !senha.equals(confirmacao))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        conta.setSenhaHash(encoder.encode(senha));
        conta.revogarSessoes();
        pedido.consumir(Instant.now());
        return 0;
    }
}
