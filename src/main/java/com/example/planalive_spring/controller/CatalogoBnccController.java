package com.example.planalive_spring.controller;

import com.example.planalive_spring.model.HabilidadeBNCC;
import com.example.planalive_spring.repository.HabilidadeBNCCRepository;
import com.example.planalive_spring.repository.UsuarioRepository;
import com.example.planalive_spring.security.PerfilMapper;
import com.example.planalive_spring.security.PerfilUsuario;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;

@RestController
@RequestMapping("/api/bncc")
public class CatalogoBnccController {
    public record Item(Long id, String codigo, String descricao, String categoria, String etapa, String origem, Integer paginaMec) {}
    public record NovoItem(String codigo, String descricao, String categoria, String etapa) {}
    private final HabilidadeBNCCRepository itens;
    private final UsuarioRepository usuarios;
    public CatalogoBnccController(HabilidadeBNCCRepository itens, UsuarioRepository usuarios) { this.itens = itens; this.usuarios = usuarios; }

    @GetMapping
    public List<Item> listar(@RequestParam(required = false) String q,
                             @RequestParam(defaultValue="false") boolean completo, Authentication auth) {
        var usuario = usuarios.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        exigirDocenteOuAdmin(usuario);
        String termo = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        return itens.pesquisar(usuario.getId(), termo, HabilidadeBNCCRepository.contem(termo), completo ? org.springframework.data.domain.Pageable.unpaged() : PageRequest.of(0, 100))
                .stream().map(this::dto).toList();
    }

    @PostMapping("/importar")
    @Transactional
    public int importar(@RequestBody List<NovoItem> dados, Authentication auth) {
        var usuario = usuarios.findByEmailIgnoreCase(auth.getName()).orElseThrow();
        if (PerfilMapper.perfil(usuario) != PerfilUsuario.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (dados.isEmpty() || dados.size() > 5000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Envie de 1 a 5000 habilidades.");
        }
        var porCodigo = new LinkedHashMap<String, NovoItem>();
        for (var entrada : dados) {
            if (entrada == null || entrada.codigo() == null || entrada.codigo().isBlank()
                    || entrada.descricao() == null || entrada.descricao().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Toda habilidade precisa de código e descrição.");
            }
            String codigo = entrada.codigo().trim().toUpperCase(Locale.ROOT);
            if (porCodigo.putIfAbsent(codigo, entrada) != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Código duplicado na importação: " + codigo);
            }
        }
        for (var registro : porCodigo.entrySet()) {
            var habilidade = itens.findByCodigoIgnoreCase(registro.getKey()).orElseGet(HabilidadeBNCC::new);
            if (habilidade.getDocente() != null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "O código já foi utilizado em uma habilidade própria: " + registro.getKey());
            }
            var entrada = registro.getValue();
            if (habilidade.getPaginaMec() != null)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Código protegido pelo catálogo do MEC: " + registro.getKey());
            habilidade.setOrigem("LOCAL");
            habilidade.setCodigo(registro.getKey());
            habilidade.setDescricao(entrada.descricao().trim());
            habilidade.setCategoria(entrada.categoria());
            habilidade.setEtapa(entrada.etapa());
            itens.save(habilidade);
        }
        return porCodigo.size();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Item criar(@RequestBody NovoItem req, Authentication auth) {
        var usuario = usuarios.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (PerfilMapper.perfil(usuario)!=PerfilUsuario.ADMIN) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (req.codigo() == null || req.codigo().isBlank() || req.descricao() == null || req.descricao().isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Código e descrição são obrigatórios.");
        String codigo = req.codigo().trim().toUpperCase(Locale.ROOT);
        var existente = itens.findByCodigoIgnoreCase(codigo);
        if (existente.isPresent()) {
            var item = existente.get();
            if (item.getDocente() == null || !item.getDocente().getId().equals(usuario.getId())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Esse código já existe no catálogo.");
            item.setDescricao(req.descricao().trim()); item.setCategoria(req.categoria()); item.setEtapa(req.etapa());
            return dto(itens.save(item));
        }
        var item = new HabilidadeBNCC(); item.setCodigo(codigo); item.setDescricao(req.descricao().trim()); item.setCategoria(req.categoria()); item.setEtapa(req.etapa()); item.setOrigem("DOCENTE"); item.setDocente(usuario);
        return dto(itens.save(item));
    }

    private Item dto(HabilidadeBNCC i) { return new Item(i.getId(), i.getCodigo(), i.getDescricao(), i.getCategoria(), i.getEtapa(), i.getOrigem() == null ? "MEC" : i.getOrigem(), i.getPaginaMec()); }
    private void exigirDocenteOuAdmin(com.example.planalive_spring.model.Usuario u) {
        var perfil = PerfilMapper.perfil(u);
        if (perfil != PerfilUsuario.ADMIN && !perfil.name().startsWith("DOCENTE_")) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}
