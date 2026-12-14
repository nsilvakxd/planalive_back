package com.example.planalive_spring.config;

import com.example.planalive_spring.dto.EmailConta;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Responde a falhas de validação sem expor detalhes internos. Mensagens
 * escritas para o usuário (como a de {@link EmailConta}) seguem no campo
 * "message"; nos demais casos o cliente usa o próprio texto.
 */
@RestControllerAdvice
public class RespostaValidacao {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> invalido(MethodArgumentNotValidException erro) {
        return erro.getBindingResult().getFieldErrors().stream()
                .filter(campo -> EmailConta.class.getSimpleName().equals(campo.getCode()))
                .findFirst()
                .map(campo -> ResponseEntity.badRequest().body(Map.of("message", campo.getDefaultMessage())))
                .orElseGet(() -> ResponseEntity.badRequest().body(Map.of()));
    }
}
