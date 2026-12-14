package com.example.planalive_spring.service;

import com.example.planalive_spring.model.HabilidadeBNCC;
import com.example.planalive_spring.repository.HabilidadeBNCCRepository;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CatalogoMec implements ApplicationRunner {
    private final HabilidadeBNCCRepository itens;

    public CatalogoMec(HabilidadeBNCCRepository itens) { this.itens = itens; }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(ApplicationArguments args) throws IOException {
        var existentes = new HashMap<String,HabilidadeBNCC>();
        for (var item : itens.findAll()) {
            if (item.getCodigo() != null) existentes.put(item.getCodigo().toUpperCase(Locale.ROOT),item);
        }
        var codigos = new HashSet<String>();
        try (var reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("bncc-mec.tsv").getInputStream(), StandardCharsets.UTF_8))) {
            String linha;
            while ((linha = reader.readLine()) != null) {
                var campos = linha.split("\t",5);
                if (campos.length != 5 || campos[4].isBlank() || !codigos.add(campos[0]))
                    throw new IOException("Catálogo BNCC inválido");
                var item = existentes.get(campos[0]);
                if (item != null && item.getDocente() != null) continue;
                if (item == null) item = new HabilidadeBNCC();
                item.setCodigo(campos[0]);
                item.setCategoria(campos[1]);
                item.setEtapa(campos[2]);
                item.setPaginaMec(Integer.valueOf(campos[3]));
                item.setDescricao(campos[4]);
                item.setOrigem("MEC");
                if (item.getId() == null) itens.save(item);
            }
        }
        if (codigos.size() != 1580) throw new IOException("Catálogo BNCC incompleto");
    }
}
