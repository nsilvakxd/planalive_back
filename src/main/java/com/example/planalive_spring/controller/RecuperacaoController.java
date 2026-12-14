package com.example.planalive_spring.controller;

import com.example.planalive_spring.service.RecuperacaoService;
import jakarta.annotation.PreDestroy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.concurrent.*;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/auth/recuperacao")
public class RecuperacaoController {
    public record Pedido(@NotBlank @Size(max=254) @Email @Pattern(regexp="[^@\\s]+@[^@\\s]+[.][^@\\s]+") String email) {}
    public record Link(String token, String senha, String confirmacao) {}
    private final RecuperacaoService service;
    private final ThreadPoolExecutor fila = new ThreadPoolExecutor(1,2,30,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(64),new ThreadPoolExecutor.DiscardPolicy());

    public RecuperacaoController(RecuperacaoService service) { this.service=service; }
    @PreDestroy public void fechar() { fila.shutdown(); }

    @PostMapping("/solicitar")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void solicitar(@RequestBody @Valid Pedido pedido) {
        fila.execute(() -> {
            try { service.enviar(pedido.email()); }
            catch (RuntimeException falha) {
                LoggerFactory.getLogger(getClass()).warn("Falha ao processar recuperação ({})",falha.getClass().getSimpleName());
            }
        });
    }

    @PostMapping("/validar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void validar(@RequestBody Link link, jakarta.servlet.http.HttpServletResponse response) {
        response.setHeader("X-Link-Remaining-Ms", Long.toString(processar(link, true)));
    }

    @PostMapping("/redefinir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void redefinir(@RequestBody Link link) { processar(link, false); }

    private long processar(Link link, boolean apenasValidar) {
        if (link.token()==null || !link.token().matches("[a-zA-Z0-9_-]{43}"))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.GONE);
        return service.redefinir(link.token(),link.senha(),link.confirmacao(),apenasValidar);
    }

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public org.springframework.http.ResponseEntity<Void> erro(org.springframework.web.server.ResponseStatusException ex) {
        return org.springframework.http.ResponseEntity.status(ex.getStatusCode()).build();
    }

    @ExceptionHandler({org.springframework.web.bind.MethodArgumentNotValidException.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class})
    public org.springframework.http.ResponseEntity<Void> invalido() {
        return org.springframework.http.ResponseEntity.badRequest().build();
    }
}
