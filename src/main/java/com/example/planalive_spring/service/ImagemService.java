package com.example.planalive_spring.service;

import com.example.planalive_spring.model.Usuario;
import com.example.planalive_spring.repository.MidiaRepository;
import com.example.planalive_spring.repository.UsuarioRepository;
import com.example.planalive_spring.security.PerfilMapper;
import com.example.planalive_spring.security.PerfilUsuario;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

@Service
public class ImagemService {
    public static final int LIMITE_BYTES = 10 * 1024 * 1024;
    private static final int MAX_DIMENSAO = 1600;
    private static final long MAX_PIXELS = 24_000_000;
    private final MidiaRepository midias;
    private final UsuarioRepository usuarios;
    private final AcessoTurma acesso;

    public record Item(Long id, String nome) {}
    public record Imagem(String tipo, byte[] bytes) {}

    public ImagemService(MidiaRepository midias, UsuarioRepository usuarios, AcessoTurma acesso) {
        this.midias = midias;
        this.usuarios = usuarios;
        this.acesso = acesso;
    }

    @Transactional
    public List<Item> listar(String email, String termo, int pagina) {
        var autor = exigirEditor(email);
        return midias.listar(autor.getId(), termo.trim().toLowerCase(Locale.ROOT), PageRequest.of(pagina, 30))
                .stream().map(item -> new Item(item.getId(), item.getNome())).toList();
    }

    @Transactional
    public Item guardar(String email, String nome, byte[] original) {
        var autor = exigirEditor(email);
        if (original.length == 0) throw imagemInvalida();
        var hash = sha256(original);
        var existente = midias.findByProprietario_IdAndArquivo_Hash(autor.getId(), hash);
        if (existente.isPresent()) {
            var item = existente.get();
            return new Item(item.getId(), item.getNome());
        }

        var imagem = otimizar(original);
        var nomeNormalizado = nome.strip().replaceAll("[\\p{Cntrl}]", "");
        if (nomeNormalizado.isBlank()) nomeNormalizado = "Imagem";
        if (nomeNormalizado.length() > 180) nomeNormalizado = nomeNormalizado.substring(0, 180);
        midias.inserirArquivo(hash, imagem.tipo(), imagem.bytes());
        midias.registrar(autor.getId(), hash, nomeNormalizado, imagem.tipo());
        var item = midias.findByProprietario_IdAndArquivo_Hash(autor.getId(), hash).orElseThrow();
        return new Item(item.getId(), item.getNome());
    }

    @Transactional
    public Imagem ler(String email, Long id) {
        var usuario = usuario(email);
        var midia = midias.findByIdAndProprietario_Id(id, usuario.getId());
        if (midia.isEmpty() && PerfilMapper.perfil(usuario) == PerfilUsuario.RESPONSAVEL) {
            var turmas = acesso.listar(usuario).stream().map(sala -> sala.getId()).toList();
            if (!turmas.isEmpty() && midias.disponivelAoResponsavel(id, turmas)) {
                midia = midias.findById(id);
            }
        }
        if (midia.isEmpty() && usuario instanceof com.example.planalive_spring.model.Docente) {
            var ids = acesso.acervos(usuario);
            if (!ids.isEmpty() && midias.disponivelNoAcervo(id, ids,
                    usuario instanceof com.example.planalive_spring.model.AuxiliarDocente)) midia = midias.findById(id);
        }
        var arquivo = midia.map(item -> item.getArquivo())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Imagem indisponível."));
        return new Imagem(arquivo.getTipo(), arquivo.getConteudo());
    }

    private Usuario usuario(String email) {
        return usuarios.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private Usuario exigirEditor(String email) {
        var usuario = usuario(email);
        if (PerfilMapper.perfil(usuario) == PerfilUsuario.RESPONSAVEL) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return usuario;
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static Imagem otimizar(byte[] original) {
        try (var stream = new MemoryCacheImageInputStream(new ByteArrayInputStream(original))) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw imagemInvalida();
            var reader = readers.next();
            try {
                var formato = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!formato.equals("png") && !formato.equals("jpeg")) throw imagemInvalida();
                reader.setInput(stream, true, true);
                int largura = reader.getWidth(0);
                int altura = reader.getHeight(0);
                if (largura < 1 || altura < 1 || (long) largura * altura > MAX_PIXELS) {
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "A imagem excede 24 megapixels.");
                }
                var originalDecodificada = reader.read(0);
                double escala = Math.min(1.0, (double) MAX_DIMENSAO / Math.max(largura, altura));
                boolean transparente = originalDecodificada.getColorModel().hasAlpha();
                var normalizada = new BufferedImage(
                        Math.max(1, (int) Math.round(largura * escala)),
                        Math.max(1, (int) Math.round(altura * escala)),
                        transparente ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
                var graphics = normalizada.createGraphics();
                try {
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    graphics.drawImage(originalDecodificada, 0, 0, normalizada.getWidth(), normalizada.getHeight(), null);
                } finally {
                    graphics.dispose();
                    originalDecodificada.flush();
                }
                var saida = new ByteArrayOutputStream();
                try (var output = new MemoryCacheImageOutputStream(saida)) {
                    ImageIO.write(normalizada, transparente || formato.equals("png") ? "png" : "jpeg", output);
                } finally {
                    normalizada.flush();
                }
                return new Imagem(transparente || formato.equals("png") ? "image/png" : "image/jpeg", saida.toByteArray());
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException ex) {
            throw imagemInvalida();
        }
    }

    private static ResponseStatusException imagemInvalida() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione uma imagem PNG ou JPEG válida.");
    }
}
