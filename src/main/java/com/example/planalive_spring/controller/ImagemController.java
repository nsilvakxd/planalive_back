package com.example.planalive_spring.controller;

import com.example.planalive_spring.service.ImagemService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/imagens")
public class ImagemController {
    private final ImagemService imagens;

    public ImagemController(ImagemService imagens) {
        this.imagens = imagens;
    }

    @GetMapping
    public List<ImagemService.Item> listar(Authentication auth, @RequestParam(defaultValue = "") String q,
                                          @RequestParam(defaultValue = "0") int pagina) {
        if (pagina < 0 || pagina > 100_000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return imagens.listar(auth.getName(), q, pagina);
    }

    @PostMapping(consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ImagemService.Item anexar(Authentication auth, @RequestParam String nome,
                                    HttpServletRequest request) throws IOException {
        if (request.getContentLengthLong() > ImagemService.LIMITE_BYTES) throw limite();
        var bytes = request.getInputStream().readNBytes(ImagemService.LIMITE_BYTES + 1);
        if (bytes.length > ImagemService.LIMITE_BYTES) throw limite();
        return imagens.guardar(auth.getName(), nome, bytes);
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> obter(Authentication auth, @PathVariable Long id) {
        var imagem = imagens.ler(auth.getName(), id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(imagem.tipo()))
                .cacheControl(CacheControl.noStore()).body(imagem.bytes());
    }

    private static ResponseStatusException limite() {
        return new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Anexe uma imagem de até 10 MB.");
    }
}
