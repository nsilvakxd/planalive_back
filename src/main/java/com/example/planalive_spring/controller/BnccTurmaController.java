package com.example.planalive_spring.controller;

import com.example.planalive_spring.service.BnccService;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/bncc/turmas/{turma}")
public class BnccTurmaController {
    private final BnccService service;
    public BnccTurmaController(BnccService service) { this.service=service; }

    @GetMapping
    public List<BnccService.Item> listar(@PathVariable Long turma, Principal usuario) {
        return service.listar(usuario.getName(),turma);
    }

    @PutMapping
    public void salvar(@PathVariable Long turma, @RequestBody BnccService.Edicao item, Principal usuario) {
        service.salvar(usuario.getName(),turma,item);
    }
}
