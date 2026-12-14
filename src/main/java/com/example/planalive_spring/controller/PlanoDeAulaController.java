package com.example.planalive_spring.controller;

import com.example.planalive_spring.dto.PlanoDeAulaRequisicao;
import com.example.planalive_spring.dto.PlanoDeAulaResposta;
import com.example.planalive_spring.dto.SalaAulaOpcao;
import com.example.planalive_spring.dto.UsuarioResposta;
import com.example.planalive_spring.service.ConflitoVersaoPlano;
import com.example.planalive_spring.service.PlanoDeAulaService;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/planos")
public class PlanoDeAulaController {
    private final PlanoDeAulaService service;

    public PlanoDeAulaController(PlanoDeAulaService service) {
        this.service = service;
    }

    @GetMapping
    public List<PlanoDeAulaResposta> listar(Authentication authentication) {
        return service.listar(authentication.getName());
    }

    @GetMapping("/acervo")
    public List<PlanoDeAulaService.Compartilhado> acervo(Authentication auth) {
        return service.acervo(auth.getName());
    }

    @GetMapping("/acervo/{turma}/auxiliares")
    public List<PlanoDeAulaService.Leitor> auxiliares(Authentication auth, @PathVariable Long turma) {
        return service.leitores(auth.getName(), turma);
    }

    @PutMapping("/acervo/{turma}/substitutos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void substituir(Authentication auth, @PathVariable Long turma, @PathVariable Long id,
                           @RequestParam boolean ativo,
                           @RequestParam(required=false) java.time.LocalDate inicio,
                           @RequestParam(required=false) java.time.LocalDate fim) {
        if (ativo && (inicio==null || fim==null))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST);
        service.substituir(auth.getName(),turma,id,ativo?inicio:null,ativo?fim:null);
    }

    @PutMapping("/acervo/{turma}/auxiliares/{auxiliar}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void permitir(Authentication auth, @PathVariable Long turma, @PathVariable Long auxiliar,
                         @RequestParam boolean ativo) {
        service.permitir(auth.getName(), turma, auxiliar, ativo);
    }

    @PutMapping("/{id}/compartilhamento")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void compartilhar(Authentication auth, @PathVariable Long id, @RequestParam boolean ativo) {
        service.compartilhar(auth.getName(), id, ativo);
    }

    @GetMapping("/turmas")
    public List<SalaAulaOpcao> listarTurmas(Authentication authentication) {
        return service.listarTurmas(authentication.getName());
    }

    @GetMapping("/docentes")
    public List<UsuarioResposta> listarDocentes(Authentication authentication) {
        return service.listarDocentes(authentication.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlanoDeAulaResposta criar(Authentication authentication, @Valid @RequestBody PlanoDeAulaRequisicao requisicao) {
        return service.criar(authentication.getName(), requisicao);
    }

    public record DestinoCopia(Long salaAulaId, String periodoPlanejamento) {}

    @PostMapping("/{id}/duplicar")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanoDeAulaResposta duplicar(Authentication authentication, @PathVariable Long id,
                                       @RequestBody DestinoCopia destino) {
        return service.duplicar(authentication.getName(), id, destino.salaAulaId(), destino.periodoPlanejamento());
    }

    @PutMapping("/{id}")
    public PlanoDeAulaResposta atualizar(Authentication authentication, @PathVariable Long id,
                                         @Valid @RequestBody PlanoDeAulaRequisicao requisicao) {
        return service.atualizar(authentication.getName(), id, requisicao);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(Authentication authentication, @PathVariable Long id) {
        service.excluir(authentication.getName(), id);
    }

    @GetMapping("/{id}/versoes")
    public List<PlanoDeAulaService.ResumoVersao> versoes(Authentication auth, @PathVariable Long id) {
        return service.versoes(auth.getName(), id);
    }

    @GetMapping("/{id}/versoes/{numero}")
    public PlanoDeAulaResposta versao(Authentication auth, @PathVariable Long id, @PathVariable long numero) {
        return service.versao(auth.getName(), id, numero);
    }

    @PostMapping("/{id}/versoes/{numero}/restaurar")
    public PlanoDeAulaResposta restaurar(Authentication auth, @PathVariable Long id, @PathVariable long numero,
                                         @RequestParam(required = false) Long versao) {
        return service.restaurar(auth.getName(), id, numero, versao);
    }

    /** Renova a presença de quem está com o editor aberto e informa a versão atual do plano. */
    @PutMapping("/{id}/edicao")
    public PlanoDeAulaService.Presenca editar(Authentication auth, @PathVariable Long id) {
        return service.presenca(auth.getName(), id);
    }

    @DeleteMapping("/{id}/edicao")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sair(Authentication auth, @PathVariable Long id) {
        service.sairDaEdicao(auth.getName(), id);
    }

    @ExceptionHandler(ConflitoVersaoPlano.class)
    public ResponseEntity<Map<String, Object>> conflito(ConflitoVersaoPlano erro) {
        var corpo = new LinkedHashMap<String, Object>();
        corpo.put("conflito", "VERSAO");
        corpo.put("message", "Este plano foi alterado por outra pessoa depois que você o abriu.");
        corpo.put("versao", erro.getVersaoAtual());
        corpo.put("alteradoPor", erro.getAlteradoPor());
        corpo.put("alteradoEm", erro.getAlteradoEm());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(corpo);
    }
}
