package com.example.planalive_spring.service;

import com.example.planalive_spring.dto.PlanoDeAulaRequisicao;
import com.example.planalive_spring.model.*;
import com.example.planalive_spring.model.enums.StatusPlano;
import com.example.planalive_spring.repository.*;
import com.example.planalive_spring.security.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class BnccService {
    private static final Pattern CODIGO = Pattern.compile("(?<![A-Z0-9])(?:EI[0-9]{2}[A-Z]{2}[0-9]{2}|EF[0-9]{2}[A-Z]{2}[0-9]{2}|EM[0-9]{2}[A-Z]{2,3}[0-9]{2,3})(?![A-Z0-9])");
    private final ObjectMapper mapper;
    private final BnccTurmaRepository itens;
    private final PlanoDeAulaRepository planos;
    private final UsuarioRepository usuarios;
    private final AcessoTurma acesso;
    private final EntityManager em;

    private final RegistroAtividades atividades;
    public BnccService(ObjectMapper mapper, BnccTurmaRepository itens, PlanoDeAulaRepository planos,
                       UsuarioRepository usuarios, AcessoTurma acesso, EntityManager em, RegistroAtividades atividades) {
        this.atividades=atividades;
        this.mapper=mapper;
        this.itens=itens;
        this.planos=planos;
        this.usuarios=usuarios;
        this.acesso=acesso;
        this.em=em;
    }

    public record Edicao(Long id, Long versao, String codigo, String contexto, boolean verificado, String original) {}
    public record Item(Long id, long versao, String codigo, String contexto, boolean verificado,
                       long rascunhos, long publicados) {}

    private SalaAula autorizar(String email, Long turma, boolean escrita) {
        var usuario=usuarios.findByEmailIgnoreCase(email).orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED));
        var sala=em.find(SalaAula.class,turma,escrita ? LockModeType.PESSIMISTIC_WRITE : LockModeType.NONE);
        if (sala==null) throw new ResponseStatusException(NOT_FOUND);
        if (PerfilMapper.perfil(usuario)!=PerfilUsuario.ADMIN && !acesso.podePublicar(usuario,sala))
            throw new ResponseStatusException(FORBIDDEN);
        return sala;
    }

    public List<Item> listar(String email, Long turma) {
        autorizar(email,turma,false);
        var usos=new TreeMap<String,long[]>();
        var registros=new HashMap<String,BnccTurma>();
        for(var i:itens.findBySala_IdOrderByCodigo(turma)) {
            registros.put(i.codigo,i);
            usos.put(i.codigo,new long[2]);
        }
        for(var p:planos.findBySalaAula_IdAndExcluidoEmIsNull(turma)) {
            for(String c:p.getCodigosBNCC())
                usos.computeIfAbsent(c.toUpperCase(Locale.ROOT),k->new long[2])[p.getStatus()==StatusPlano.PUBLICADO?1:0]++;
        }
        return usos.entrySet().stream().map(e->{
            var i=registros.getOrDefault(e.getKey(),new BnccTurma());
            return new Item(i.id,i.versao,e.getKey(),i.contexto,i.verificado,e.getValue()[0],e.getValue()[1]);
        }).toList();
    }

    public void salvar(String email, Long turma, Edicao req) {
        var sala=autorizar(email,turma,true);
        String codigo=Objects.toString(req.codigo(),"").trim().toUpperCase(Locale.ROOT);
        String contexto=Objects.toString(req.contexto(),"").trim();
        if(!CODIGO.matcher(codigo).matches() || (req.verificado() && contexto.isBlank()))
            throw new ResponseStatusException(BAD_REQUEST);
        var todos=itens.findBySala_IdOrderByCodigo(turma);
        var item=req.id()==null ? new BnccTurma() : todos.stream().filter(i->i.id.equals(req.id()))
                .findFirst().orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if((req.id()!=null && !Objects.equals(req.versao(),item.versao))
                || todos.stream().anyMatch(i->i!=item && codigo.equals(i.codigo)))
            throw new ResponseStatusException(CONFLICT);
        boolean mudou=!codigo.equals(item.codigo) || !contexto.equals(item.contexto) || req.verificado()!=item.verificado;
        if(!mudou) return;
        // Primeira contextualização mantém os vínculos. Revisões exigem nova seleção.
        String anterior=item.id==null ? Objects.requireNonNullElse(req.original(),codigo) : item.codigo;
        if(item.id==null && todos.stream().anyMatch(i->i.codigo.equalsIgnoreCase(anterior)))
            throw new ResponseStatusException(CONFLICT);
        var vinculados=planos.findBySalaAula_IdAndExcluidoEmIsNull(turma);
        if(item.verificado || !codigo.equalsIgnoreCase(anterior)) {
            for(var p:vinculados) {
                if(p.getStatus()!=StatusPlano.RASCUNHO || !p.getCodigosBNCC().removeIf(anterior::equalsIgnoreCase)) continue;
                p.getHabilidadesBNCC().removeIf(h->anterior.equalsIgnoreCase(h.getCodigo()));
                p.bnccContextos.remove(anterior);
                p.bnccIgnoradas.add(anterior);
                p.bnccRevisao=true;
                p.bnccRevisaoId=Objects.requireNonNullElse(p.bnccRevisaoId,0L)+1;
            }
        }
        item.codigo=codigo;
        item.contexto=contexto;
        item.sala=sala;
        item.verificado=req.verificado();
        itens.saveAndFlush(item);
        atividades.registrar(sala, item.verificado ? "BNCC_VERIFICAR" : "BNCC_EDITAR",item.id,codigo);
        if(item.verificado) {
            for(var p:vinculados) {
                if(p.getStatus()==StatusPlano.RASCUNHO && p.getCodigosBNCC().contains(codigo)) validar(p);
            }
        }
    }

    private void detectar(Set<String> saida, String texto) {
        if(texto==null) return;
        if(texto.stripLeading().startsWith("[")) {
            try {
                var delta=mapper.readTree(texto);
                if(delta.isArray() && delta.path(0).has("insert")) {
                    var plain=new StringBuilder();
                    for(var op:delta) plain.append(op.path("insert").asText(" "));
                    texto=plain.toString();
                }
            } catch(com.fasterxml.jackson.core.JsonProcessingException ignored) { /* texto comum */ }
        }
        var m=CODIGO.matcher(texto.toUpperCase(Locale.ROOT));
        while(m.find()) saida.add(m.group());
    }

    public List<String> codigos(PlanoDeAula p, PlanoDeAulaRequisicao req) {
        if(p.getId()!=null && !Objects.equals(p.bnccRevisaoId,req.bnccRevisaoId()))
            throw new ResponseStatusException(CONFLICT);
        var tags=new LinkedHashSet<String>();
        detectar(tags,req.titulo());
        detectar(tags,req.tema());
        detectar(tags,req.objetivo());
        detectar(tags,req.metodologia());
        if(req.blocks()!=null) for(var bloco:req.blocks()) {
            detectar(tags,bloco.title());
            detectar(tags,bloco.value());
            if(bloco.items()!=null) bloco.items().forEach(v->detectar(tags,v));
        }
        p.bnccIgnoradas.clear();
        if(req.bnccIgnoradas()!=null) req.bnccIgnoradas().forEach(v->detectar(p.bnccIgnoradas,v));
        tags.removeAll(p.bnccIgnoradas);
        if(req.bncc()!=null) for(String raw:req.bncc()) {
            if(raw==null || raw.isBlank()) continue;
            var c=raw.trim().toUpperCase(Locale.ROOT);
            if(c.length()>255) throw new ResponseStatusException(BAD_REQUEST);
            tags.add(c);
            p.bnccIgnoradas.remove(c);
        }
        return List.copyOf(tags);
    }

    public void validar(PlanoDeAula p) {
        p.bnccContextos.clear();
        var tags=p.getCodigosBNCC();
        if(p.getSalaAula()!=null) {
            em.lock(p.getSalaAula(),LockModeType.PESSIMISTIC_READ);
            for(var i:itens.findBySala_IdOrderByCodigo(p.getSalaAula().getId()))
                if(i.verificado && tags.contains(i.codigo)) p.bnccContextos.put(i.codigo,i.contexto);
        }
        boolean pendente=p.bnccContextos.size()!=tags.size() || (p.bnccRevisaoId!=null && tags.isEmpty());
        if(pendente && p.getStatus()==StatusPlano.PUBLICADO) throw new ResponseStatusException(UNPROCESSABLE_ENTITY);
        p.bnccRevisao=pendente;
    }
}
