package com.example.planalive_spring.service;

import com.example.planalive_spring.dto.BlocoPlanoRequisicao;
import com.example.planalive_spring.dto.PlanoDeAulaRequisicao;
import com.example.planalive_spring.dto.PlanoDeAulaResposta;
import com.example.planalive_spring.dto.SalaAulaOpcao;
import com.example.planalive_spring.dto.UsuarioResposta;
import com.example.planalive_spring.model.BlocoPlanoAula;
import com.example.planalive_spring.model.PlanoDeAula;
import com.example.planalive_spring.model.SalaAula;
import com.example.planalive_spring.model.Usuario;
import com.example.planalive_spring.model.EventoAcervo;
import com.example.planalive_spring.model.enums.StatusPlano;
import com.example.planalive_spring.repository.PlanoDeAulaRepository;
import com.example.planalive_spring.repository.SalaAulaRepository;
import com.example.planalive_spring.repository.UsuarioRepository;
import com.example.planalive_spring.repository.VinculoResponsavelTurmaRepository;
import com.example.planalive_spring.repository.MidiaRepository;
import com.example.planalive_spring.repository.HabilidadeBNCCRepository;
import com.example.planalive_spring.repository.VersaoPlanoRepository;
import com.example.planalive_spring.model.VersaoPlano;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.planalive_spring.security.PerfilMapper;
import com.example.planalive_spring.security.PerfilUsuario;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;

@Service
public class PlanoDeAulaService {
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager em;

    public record Compartilhado(PlanoDeAulaResposta plano, String autor, boolean proprio, boolean gerencia) {}
    public record Leitor(Long id, String nome, String email, boolean autorizado, boolean substituto,
                         java.time.LocalDate inicio, java.time.LocalDate fim) {}

    @Transactional
    public List<Compartilhado> acervo(String email) {
        var usuario = usuarioAtual(email);
        exigirEditor(usuario);
        if (PerfilMapper.perfil(usuario) == PerfilUsuario.ADMIN)
            return planos.findByAutor_IdAndExcluidoEmIsNullOrderByDataCriacaoDesc(usuario.getId())
                    .stream().filter(PlanoDeAula::isCompartilhado)
                    .map(p -> new Compartilhado(PlanoDeAulaResposta.de(p), usuario.getNome(), true, true)).toList();
        var ids = acesso.acervos(usuario);
        if (ids.isEmpty()) return List.of();
        return planos.acervo(ids, PerfilMapper.perfil(usuario)==PerfilUsuario.DOCENTE_AUXILIAR)
                .stream().map(p -> new Compartilhado(PlanoDeAulaResposta.de(p), p.getAutor().getNome(),
                        p.getAutor().getId().equals(usuario.getId()), acesso.podePublicar(usuario, p.getSalaAula())
                        || acesso.auxiliarDoTitular(usuario,p))).toList();
    }

    private SalaAula turmaTitular(String email, Long id) {
        var sala = salas.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var operador = usuarioAtual(email);
        if (PerfilMapper.perfil(operador) != PerfilUsuario.ADMIN &&
                (sala.getTitular() == null || !sala.getTitular().getId().equals(operador.getId())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return sala;
    }

    @Transactional
    public List<Leitor> leitores(String email, Long id) {
        var turma = turmaTitular(email, id);
        return usuarios.findAllByOrderByNomeAsc().stream()
                .filter(u -> u instanceof com.example.planalive_spring.model.AuxiliarDocente ||
                        u instanceof com.example.planalive_spring.model.SubstitutoDocente sub &&
                        (sub.getSalaAula() == null || sub.getSalaAula().getId().equals(id)))
                .map(u -> u instanceof com.example.planalive_spring.model.SubstitutoDocente sub
                        ? new Leitor(u.getId(),u.getNome(),u.getEmail(),sub.getSalaAula()!=null,true,
                            sub.getDataInicioVigencia(),sub.getDataFimVigencia())
                        : new Leitor(u.getId(), u.getNome(), u.getEmail(), turma.getLeitoresAcervo().contains(u.getId()),false,null,null))
                .toList();
    }

    @Transactional
    public void substituir(String email, Long turmaId, Long id, java.time.LocalDate inicio, java.time.LocalDate fim) {
        var sala = turmaTitular(email, turmaId);
        var sub = usuarios.bloquearParaAtualizacao(id).flatMap(usuarios::findById)
                .filter(com.example.planalive_spring.model.SubstitutoDocente.class::isInstance)
                .map(com.example.planalive_spring.model.SubstitutoDocente.class::cast)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (sub.getSalaAula()!=null && !sub.getSalaAula().getId().equals(turmaId))
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        if (inicio != null && (fim == null || fim.isBefore(inicio) ||
                sub.getStatus()!=com.example.planalive_spring.model.enums.StatusUsuario.ATIVO))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (inicio == null && sub.getSalaAula()==null) return;
        if (inicio != null && sub.getSalaAula()!=null && inicio.equals(sub.getDataInicioVigencia()) && fim.equals(sub.getDataFimVigencia())) return;
        atividades.registrar(sala, inicio == null ? "SUB_REMOVER" : sub.getSalaAula()==null ? "SUB_VINCULAR" : "SUB_VIGENCIA",
                id, sub.getNome() + (inicio == null ? "" : " · " + inicio + " a " + fim));
        avisos.paraUsuario(inicio == null ? "SUBSTITUICAO_ENCERRADA" : "SUBSTITUICAO_DEFINIDA", id, sala,
                inicio == null ? "Substituição encerrada: " + sala.getNome() : "Substituição na turma " + sala.getNome(),
                inicio == null ? "Sua atuação como docente substituto nesta turma foi encerrada."
                        : "Período de atuação: " + data(inicio) + " a " + data(fim) + ".");
        sub.setSalaAula(inicio == null ? null : sala);
        sub.setDataInicioVigencia(inicio);
        sub.setDataFimVigencia(fim);
        sub.revogarSessoes();
        em.persist(new EventoAcervo(turmaId,null,id,email,inicio==null?"REMOVER_SUBSTITUTO":"VINCULAR_SUBSTITUTO"));
    }

    @Transactional
    public void permitir(String email, Long turmaId, Long auxiliarId, boolean permitir) {
        var turma = turmaTitular(email, turmaId);
        em.lock(turma, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        var auxiliar = usuarios.findById(auxiliarId).filter(u -> !u.excluido())
                .filter(u -> u instanceof com.example.planalive_spring.model.AuxiliarDocente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (permitir && auxiliar.getStatus() != com.example.planalive_spring.model.enums.StatusUsuario.ATIVO)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        boolean mudou = permitir ? turma.getLeitoresAcervo().add(auxiliarId) : turma.getLeitoresAcervo().remove(auxiliarId);
        if (mudou) em.persist(new EventoAcervo(turmaId, null, auxiliarId, email, permitir ? "CONCEDER" : "REVOGAR"));
        if (mudou) {
            atividades.registrar(turma, permitir ? "AUX_VINCULAR" : "AUX_REMOVER", auxiliarId, auxiliar.getNome());
            avisos.paraUsuario(permitir ? "ACESSO_CONCEDIDO" : "ACESSO_REVOGADO", auxiliarId, turma,
                    (permitir ? "Acesso liberado ao acervo de " : "Acesso encerrado ao acervo de ") + turma.getNome(),
                    permitir ? "Você já pode consultar os planos compartilhados desta turma."
                            : "Os planos compartilhados desta turma deixaram de aparecer no seu acervo.");
        }
    }

    private static String data(java.time.LocalDate dia) {
        return dia.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private void avisarPublicacao(PlanoDeAula plano) {
        if (plano.getStatus() != StatusPlano.PUBLICADO || plano.getSalaAula() == null) return;
        avisos.paraTurma("PLANO_PUBLICADO", plano.getSalaAula(), plano.getId(), "Novo plano publicado: " + plano.getTitulo(),
                plano.getSalaAula().getNome() + " · " + plano.getAutor().getNome());
    }

    @Transactional
    public void compartilhar(String email, Long id, boolean ativo) {
        var usuario = usuarioAtual(email);
        var plano = planos.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var sala = plano.getSalaAula();
        boolean proprio = plano.getAutor().getId().equals(usuario.getId());
        boolean titular = sala != null && sala.getTitular() != null && sala.getTitular().getId().equals(usuario.getId());
        if (sala == null || (ativo ? !proprio || (PerfilMapper.perfil(usuario)!=PerfilUsuario.ADMIN && !acesso.podePublicar(usuario, sala))
                : !proprio && !(titular && plano.isCompartilhado())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (plano.isCompartilhado() != ativo) {
            plano.setCompartilhado(ativo);
            atividades.plano(plano, ativo ? "PLANO_COMPARTILHAR" : "PLANO_RETIRAR");
            em.persist(new EventoAcervo(sala.getId(), id, null, email, ativo ? "COMPARTILHAR" : "RETIRAR"));
            if (ativo) avisos.paraTurma("PLANO_COMPARTILHADO", sala, id, "Plano compartilhado: " + plano.getTitulo(),
                    "Acervo de " + sala.getNome() + " · " + usuario.getNome());
        }
    }

    private Long copiarMidia(Long midiaId, Long origem, Long destino) {
        if (midiaId == null || origem.equals(destino)) return midiaId;
        var midia = midias.findByIdAndProprietario_Id(midiaId, origem)
                .filter(m -> m.getArquivo() != null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Imagem indisponível."));
        String hash = midia.getArquivo().getHash();
        midias.registrar(destino, hash, midia.getNome(), midia.getTipo());
        return midias.findByProprietario_IdAndArquivo_Hash(destino, hash).orElseThrow().getId();
    }

    private final PlanoDeAulaRepository planos;
    private final UsuarioRepository usuarios;
    private final SalaAulaRepository salas;
    private final HabilidadeBNCCRepository habilidades;
    private final AcessoTurma acesso;
    private final VinculoResponsavelTurmaRepository vinculos;
    private final MidiaRepository midias;
    private final BnccService bncc;

    private final RegistroAtividades atividades;
    private final VersaoPlanoRepository versoes;
    private final PresencaEdicao presenca;
    private final ObjectMapper json;
    private final FilaNotificacoes avisos;
    public PlanoDeAulaService(PlanoDeAulaRepository planos, UsuarioRepository usuarios, SalaAulaRepository salas, HabilidadeBNCCRepository habilidades, AcessoTurma acesso, VinculoResponsavelTurmaRepository vinculos, MidiaRepository midias, BnccService bncc, RegistroAtividades atividades,
                              VersaoPlanoRepository versoes, PresencaEdicao presenca, ObjectMapper json, FilaNotificacoes avisos) {
        this.avisos = avisos;
        this.versoes = versoes;
        this.presenca = presenca;
        this.json = json;
        this.atividades = atividades;
        this.bncc = bncc;
        this.planos = planos;
        this.usuarios = usuarios;
        this.salas = salas;
        this.habilidades = habilidades;
        this.acesso = acesso;
        this.vinculos = vinculos;
        this.midias = midias;
    }

    @Transactional
    public List<PlanoDeAulaResposta> listar(String email) {
        Usuario usuario = usuarioAtual(email);
        List<PlanoDeAula> resultado;
        if (PerfilMapper.perfil(usuario) == PerfilUsuario.RESPONSAVEL) {
            var turmas = acesso.listar(usuario).stream().map(SalaAula::getId).toList();
            if (turmas.isEmpty()) return List.of();
            resultado = planos.findBySalaAula_IdInAndStatusAndExcluidoEmIsNullOrderByDataCriacaoDesc(turmas, StatusPlano.PUBLICADO);
        } else {
            resultado = planos.findByAutor_IdAndExcluidoEmIsNullOrderByDataCriacaoDesc(usuario.getId());
        }
        return resultado.stream().map(PlanoDeAulaResposta::de).toList();
    }

    @Transactional
    public List<SalaAulaOpcao> listarTurmas(String email) {
        var usuario = usuarioAtual(email);
        var turmas = acesso.listar(usuario);
        boolean responsavel = PerfilMapper.perfil(usuario) == PerfilUsuario.RESPONSAVEL;
        var alunos = new HashMap<Long, Long>();
        if (!responsavel && !turmas.isEmpty()) {
            vinculos.contarAlunosPorTurma(turmas.stream().map(SalaAula::getId).toList())
                    .forEach(contagem -> alunos.put(contagem.getTurmaId(), contagem.getQuantidade()));
        }
        return turmas.stream()
                .map(sala -> SalaAulaOpcao.de(sala, acesso.podePublicar(usuario, sala),
                        responsavel ? null : alunos.getOrDefault(sala.getId(), 0L))).toList();
    }

    @Transactional
    public List<UsuarioResposta> listarDocentes(String email) {
        Usuario solicitante = usuarioAtual(email);
        exigirEditor(solicitante);
        return usuarios.findAllByOrderByNomeAsc().stream()
                .filter(u -> PerfilMapper.perfil(u).name().startsWith("DOCENTE_") && u.getStatus() == com.example.planalive_spring.model.enums.StatusUsuario.ATIVO)
                .map(UsuarioResposta::de).toList();
    }

    @Transactional
    public PlanoDeAulaResposta criar(String email, PlanoDeAulaRequisicao requisicao) {
        Usuario autor = usuarioAtual(email);
        exigirEditor(autor);
        PlanoDeAula plano = new PlanoDeAula();
        plano.setAutor(autor);
        plano.setDataCriacao(LocalDateTime.now());
        atualizar(plano, requisicao, autor);
        plano.registrarAlteracao(autor);
        planos.saveAndFlush(plano);
        registrarVersao(plano, autor);
        atividades.plano(plano, plano.getStatus()==StatusPlano.PUBLICADO ? "PLANO_PUBLICAR" : "PLANO_CRIAR");
        avisarPublicacao(plano);
        if (requisicao.compartilhar()) compartilhar(email,plano.getId(),true);
        return PlanoDeAulaResposta.de(plano);
    }

    @Transactional
    public PlanoDeAulaResposta duplicar(String email, Long id, Long destino, String periodo) {
        Usuario autor = usuarioAtual(email);
        exigirEditor(autor);
        var original = planos.findByIdAndExcluidoEmIsNull(id)
                .filter(p -> p.getAutor().getId().equals(autor.getId())
                        || acesso.auxiliarDoTitular(autor,p)
                        || p.isCompartilhado() && acesso.podeLerAcervo(autor, p.getSalaAula()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plano não encontrado."));
        var fonte = PlanoDeAulaResposta.de(original);
        var blocos = fonte.blocks().stream().map(b -> new BlocoPlanoRequisicao(
                null, b.type(), b.title(), b.value(), b.time(), b.dayDate(), b.image(),
                b.imageAlign(), copiarMidia(b.mediaId(), original.getAutor().getId(), autor.getId()),
                b.imageWidth(), b.rows(), b.cols(), b.items())).toList();
        String sufixo = " (Cópia)";
        String titulo = fonte.title().codePoints().limit(255 - sufixo.length())
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
        if (periodo != null && periodo.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Período muito longo.");
        }
        var dados = new PlanoDeAulaRequisicao(titulo + sufixo, fonte.objective(), fonte.methodology(),
                null, fonte.subject(), fonte.theme(), fonte.teachers(), fonte.auxiliaries(), null,
                periodo == null ? fonte.planningPeriod() : periodo.trim(), StatusPlano.RASCUNHO.name(),
                fonte.bncc(), blocos, destino, fonte.bnccIgnoradas(), null, false, null);
        var copia = new PlanoDeAula();
        copia.setAutor(autor);
        copia.setDataCriacao(LocalDateTime.now());
        // A cópia não pode contornar uma revisão que removeu o último vínculo.
        if (fonte.bnccRevisaoId() != null && fonte.bncc().isEmpty()) copia.bnccRevisaoId = 1L;
        atualizar(copia, dados, autor);
        copia.registrarAlteracao(autor);
        planos.saveAndFlush(copia);
        registrarVersao(copia, autor);
        atividades.registrar(copia.getSalaAula(),"PLANO_COPIAR",copia.getId(),copia.getTitulo()+" · origem #"+id);
        return PlanoDeAulaResposta.de(copia);
    }

    public record ResumoVersao(long numero, String titulo, String autor, LocalDateTime criadoEm, boolean atual) {}
    public record Presenca(long versao, String alteradoPor, LocalDateTime alteradoEm, List<String> editores) {}

    private static final int VERSOES_GUARDADAS = 30;

    /** Plano que o usuário pode editar: próprio, do titular para o auxiliar autorizado ou compartilhado na turma que publica. */
    private PlanoDeAula planoEditavel(Usuario usuario, Long id) {
        return planos.findByIdAndExcluidoEmIsNull(id)
                .filter(p -> p.getAutor().getId().equals(usuario.getId())
                        || acesso.auxiliarDoTitular(usuario,p)
                        || p.isCompartilhado() && acesso.podePublicar(usuario, p.getSalaAula()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plano não encontrado."));
    }

    private static Usuario editorDe(PlanoDeAula plano) {
        return plano.getAlteradoPor() != null ? plano.getAlteradoPor() : plano.getAutor();
    }

    private static LocalDateTime alteradoEmDe(PlanoDeAula plano) {
        return plano.getAlteradoEm() != null ? plano.getAlteradoEm() : plano.getDataCriacao();
    }

    private void registrarVersao(PlanoDeAula plano, Usuario autor, LocalDateTime instante) {
        try {
            versoes.save(new VersaoPlano(plano.getId(), plano.getVersao(), plano.getTitulo(),
                    json.writeValueAsString(PlanoDeAulaResposta.de(plano)), autor, instante));
        } catch (JsonProcessingException erro) {
            throw new IllegalStateException("Não foi possível registrar a versão do plano.", erro);
        }
        var salvas = versoes.findByPlanoIdOrderByNumeroDesc(plano.getId());
        if (salvas.size() > VERSOES_GUARDADAS) versoes.deleteAll(salvas.subList(VERSOES_GUARDADAS, salvas.size()));
    }

    private void registrarVersao(PlanoDeAula plano, Usuario autor) {
        registrarVersao(plano, autor, alteradoEmDe(plano));
    }

    private PlanoDeAulaResposta lerVersao(VersaoPlano versao) {
        try {
            return json.readValue(versao.getConteudo(), PlanoDeAulaResposta.class);
        } catch (JsonProcessingException erro) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Não foi possível ler esta versão.");
        }
    }

    @Transactional
    public PlanoDeAulaResposta atualizar(String email, Long id, PlanoDeAulaRequisicao requisicao) {
        return atualizar(email, id, requisicao, java.util.Set.of(), false);
    }

    @Transactional
    public List<ResumoVersao> versoes(String email, Long id) {
        Usuario usuario = usuarioAtual(email);
        exigirEditor(usuario);
        var plano = planoEditavel(usuario, id);
        var lista = new ArrayList<ResumoVersao>();
        var salvas = versoes.findByPlanoIdOrderByNumeroDesc(id);
        // Planos anteriores ao histórico só têm a versão atual, ainda sem retrato salvo.
        if (salvas.stream().noneMatch(v -> v.getNumero() == plano.getVersao())) {
            var editor = editorDe(plano);
            lista.add(new ResumoVersao(plano.getVersao(), plano.getTitulo(),
                    editor == null ? null : editor.getNome(), alteradoEmDe(plano), true));
        }
        for (var v : salvas) {
            lista.add(new ResumoVersao(v.getNumero(), v.getTitulo(),
                    v.getAutor() == null ? null : v.getAutor().getNome(), v.getCriadoEm(), v.getNumero() == plano.getVersao()));
        }
        lista.sort(java.util.Comparator.comparingLong(ResumoVersao::numero).reversed());
        return lista;
    }

    @Transactional
    public PlanoDeAulaResposta versao(String email, Long id, long numero) {
        Usuario usuario = usuarioAtual(email);
        exigirEditor(usuario);
        var plano = planoEditavel(usuario, id);
        if (numero == plano.getVersao()) return PlanoDeAulaResposta.de(plano);
        return lerVersao(versoes.findByPlanoIdAndNumero(id, numero)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Versão não encontrada.")));
    }

    /**
     * Aplica o conteúdo de uma versão anterior como nova versão. Turma, status e
     * compartilhamento atuais são mantidos; a versão substituída continua no histórico.
     */
    @Transactional
    public PlanoDeAulaResposta restaurar(String email, Long id, long numero, Long versaoEsperada) {
        Usuario usuario = usuarioAtual(email);
        exigirEditor(usuario);
        var plano = planoEditavel(usuario, id);
        if (numero == plano.getVersao())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Esta já é a versão atual.");
        var fonte = lerVersao(versoes.findByPlanoIdAndNumero(id, numero)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Versão não encontrada.")));
        var blocos = fonte.blocks() == null ? List.<BlocoPlanoRequisicao>of() : fonte.blocks().stream()
                .map(b -> new BlocoPlanoRequisicao(null, b.type(), b.title(), b.value(), b.time(), b.dayDate(),
                        b.image(), b.imageAlign(), b.mediaId(), b.imageWidth(), b.rows(), b.cols(), b.items()))
                .toList();
        var imagens = blocos.stream().map(BlocoPlanoRequisicao::mediaId)
                .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        var sala = plano.getSalaAula();
        var dados = new PlanoDeAulaRequisicao(fonte.title(), fonte.objective(), fonte.methodology(),
                plano.getTurmaNome(), fonte.subject(), fonte.theme(), fonte.teachers(), fonte.auxiliaries(),
                plano.getUnidadeEscolar(), fonte.planningPeriod(),
                plano.getStatus() == null ? StatusPlano.RASCUNHO.name() : plano.getStatus().name(),
                fonte.bncc(), blocos, sala == null ? null : sala.getId(),
                fonte.bnccIgnoradas(), plano.bnccRevisaoId, false, versaoEsperada);
        return atualizar(email, id, dados, imagens, true);
    }

    @Transactional
    public Presenca presenca(String email, Long id) {
        Usuario usuario = usuarioAtual(email);
        exigirEditor(usuario);
        var plano = planoEditavel(usuario, id);
        var editor = editorDe(plano);
        return new Presenca(plano.getVersao(), editor == null ? null : editor.getNome(), alteradoEmDe(plano),
                presenca.renovar(id, usuario.getId(), usuario.getNome()));
    }

    public void sairDaEdicao(String email, Long id) {
        usuarios.findByEmailIgnoreCase(email).ifPresent(usuario -> presenca.sair(id, usuario.getId()));
    }

    private PlanoDeAulaResposta atualizar(String email, Long id, PlanoDeAulaRequisicao requisicao,
                                          java.util.Set<Long> imagensRestauradas, boolean restauracao) {
        Usuario usuario = usuarioAtual(email);
        exigirEditor(usuario);
        // Bloqueia a linha do plano: a conferência e o incremento da versão ficam atômicos.
        em.find(PlanoDeAula.class, id, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        PlanoDeAula plano = planoEditavel(usuario, id);
        if (requisicao.versao() != null && requisicao.versao() != plano.getVersao()) {
            var editor = editorDe(plano);
            throw new ConflitoVersaoPlano(plano.getVersao(), editor == null ? null : editor.getNome(), alteradoEmDe(plano));
        }
        boolean auxiliar = acesso.auxiliarDoTitular(usuario, plano);
        if (auxiliar && !plano.getStatus().name().equalsIgnoreCase(requisicao.status().trim()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "O auxiliar não pode alterar a publicação.");
        if (!auxiliar) exigirGestaoDoPublicado(usuario, plano);
        if (plano.isCompartilhado() || auxiliar) {
            if (!plano.getSalaAula().getId().equals(requisicao.salaAulaId()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Retire o plano do acervo antes de mudar de turma.");
            em.persist(new EventoAcervo(requisicao.salaAulaId(), id, null, email, "EDITAR_" + requisicao.status()));
        }
        // Planos anteriores ao histórico ganham o retrato do estado atual antes da primeira alteração.
        if (!versoes.existsByPlanoIdAndNumero(plano.getId(), plano.getVersao()))
            registrarVersao(plano, editorDe(plano));
        var anterior = plano.getStatus();
        atualizar(plano, requisicao, usuario, auxiliar, imagensRestauradas);
        plano.registrarAlteracao(usuario);
        planos.flush();
        registrarVersao(plano, usuario);
        atividades.plano(plano, restauracao ? "PLANO_RESTAURAR" : anterior == plano.getStatus() ? "PLANO_EDITAR"
                : plano.getStatus()==StatusPlano.PUBLICADO ? "PLANO_PUBLICAR" : "PLANO_DESPUBLICAR");
        if (anterior != plano.getStatus()) avisarPublicacao(plano);
        return PlanoDeAulaResposta.de(plano);
    }

    @Transactional
    public void excluir(String email, Long id) {
        Usuario usuario = usuarioAtual(email);
        exigirEditor(usuario);
        PlanoDeAula plano = planos.findByIdAndAutor_IdAndExcluidoEmIsNull(id, usuario.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plano não encontrado."));
        exigirGestaoDoPublicado(usuario, plano);
        plano.setExcluidoEm(LocalDateTime.now());
        atividades.plano(plano, "PLANO_EXCLUIR");
    }

    private Usuario usuarioAtual(String email) {
        return usuarios.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private void exigirEditor(Usuario usuario) {
        PerfilUsuario perfil = PerfilMapper.perfil(usuario);
        if (perfil != PerfilUsuario.ADMIN && !perfil.name().startsWith("DOCENTE_")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Apenas administrador e docentes podem editar planos.");
        }
    }

    private void exigirGestaoDoPublicado(Usuario usuario, PlanoDeAula plano) {
        if (plano.getStatus() == StatusPlano.PUBLICADO
                && (plano.getSalaAula() == null || !acesso.podePublicar(usuario, plano.getSalaAula()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente o docente responsável pela turma pode alterar um plano publicado.");
        }
    }

    private void atualizar(PlanoDeAula plano, PlanoDeAulaRequisicao req, Usuario usuario) {
        atualizar(plano,req,usuario,false,java.util.Set.of());
    }

    private void atualizar(PlanoDeAula plano, PlanoDeAulaRequisicao req, Usuario usuario, boolean manterPublicacao,
                           java.util.Set<Long> imagensRestauradas) {
        if (!java.util.Objects.equals(plano.getProfessores(), req.professores())) validarDocentes(req.professores(), true);
        if (!java.util.Objects.equals(plano.getAuxiliares(), req.auxiliares())) validarDocentes(req.auxiliares(), false);
        plano.setTitulo(req.titulo().trim());
        plano.setObjetivo(req.objetivo());
        plano.setMetodologia(req.metodologia());
        plano.setTurmaNome(req.turma());
        plano.setComponenteCurricular(req.componenteCurricular());
        plano.setTema(req.tema());
        plano.setProfessores(req.professores());
        plano.setAuxiliares(req.auxiliares());
        plano.setUnidadeEscolar(req.unidadeEscolar());
        plano.setPeriodoPlanejamento(req.periodoPlanejamento());
        try {
            plano.setStatus(StatusPlano.valueOf(req.status().trim().toUpperCase()));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status deve ser RASCUNHO ou PUBLICADO.");
        }
        var codigos = bncc.codigos(plano, req);
        var vinculadas = codigos.stream()
                .flatMap(codigo -> habilidades.findByCodigoIgnoreCase(codigo).stream())
                .distinct()
                .toList();
        plano.getCodigosBNCC().clear();
        plano.getCodigosBNCC().addAll(codigos);
        plano.getHabilidadesBNCC().clear();
        plano.getHabilidadesBNCC().addAll(vinculadas);
        if (req.salaAulaId() == null) {
            if (plano.getStatus() == StatusPlano.PUBLICADO) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vincule o plano a uma turma antes de publicar.");
            }
            plano.setSalaAula(null);
        } else {
            SalaAula sala = salas.findById(req.salaAulaId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Turma não encontrada."));
            if (!acesso.podeAcessar(usuario, sala)
                    || plano.getStatus() == StatusPlano.PUBLICADO && !manterPublicacao && !acesso.podePublicar(usuario, sala)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Seu perfil não pode salvar o plano com esse status nesta turma.");
            }
            plano.setSalaAula(sala);
            plano.setTurmaNome(sala.getNome());
            plano.setUnidadeEscolar(sala.getUnidadeEscolar());
        }

        bncc.validar(plano);
        var imagensAnteriores = plano.getBlocos().stream().filter(b -> b.getMidia() != null)
                .map(b -> b.getMidia().getId()).collect(java.util.stream.Collectors.toSet());
        plano.getBlocos().clear();
        if (req.blocks() != null) {
            int ordem = 0;
            for (BlocoPlanoRequisicao entrada : req.blocks()) {
                BlocoPlanoAula bloco = new BlocoPlanoAula();
                bloco.setPlanoDeAula(plano);
                bloco.setOrdem(ordem++);
                bloco.setTipo(entrada.type().trim().toLowerCase());
                bloco.setTitulo(entrada.title());
                bloco.setValor(entrada.value());
                bloco.setHorario(entrada.time());
                bloco.setDataDia(entrada.dayDate());
                bloco.setImagem(entrada.image());
                if ("image".equals(bloco.getTipo())) {
                    bloco.setLarguraImagem(entrada.imageWidth());
                    if (entrada.mediaId() != null) {
                        var autorId = plano.getAutor().getId();
                        // Imagens de uma versão restaurada já pertencem à biblioteca do autor.
                        Long imagem = imagensAnteriores.contains(entrada.mediaId())
                                || imagensRestauradas.contains(entrada.mediaId()) ? entrada.mediaId()
                                : copiarMidia(entrada.mediaId(), usuario.getId(), autorId);
                        var midia = midias.findByIdAndProprietario_Id(imagem, autorId)
                                .filter(item -> item.getArquivo() != null)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Imagem indisponível na sua biblioteca."));
                        bloco.setMidia(midia);
                        bloco.setImagem(null);
                    }
                }
                bloco.setAlinhamentoImagem(entrada.imageAlign());
                bloco.setLinhas(entrada.rows());
                bloco.setColunas(entrada.cols());
                bloco.setItens(entrada.items() == null ? new ArrayList<>() : new ArrayList<>(entrada.items()));
                plano.getBlocos().add(bloco);
            }
        }
    }

    private void validarDocentes(String nomes, boolean apenasTitulares) {
        if (nomes == null || nomes.isBlank()) return;
        var cadastrados = usuarios.findAllByOrderByNomeAsc().stream()
                .filter(u -> apenasTitulares
                        ? PerfilMapper.perfil(u) == PerfilUsuario.DOCENTE_TITULAR
                        : PerfilMapper.perfil(u) == PerfilUsuario.DOCENTE_AUXILIAR || PerfilMapper.perfil(u) == PerfilUsuario.DOCENTE_SUBSTITUTO)
                .filter(u -> u.getStatus() == com.example.planalive_spring.model.enums.StatusUsuario.ATIVO)
                .map(u -> u.getNome().trim().toLowerCase(java.util.Locale.ROOT))
                .collect(java.util.stream.Collectors.toSet());
        for (String nome : nomes.split(",")) {
            if (!cadastrados.contains(nome.trim().toLowerCase(java.util.Locale.ROOT))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Selecione " + (apenasTitulares ? "docentes titulares" : "auxiliares ou substitutos") + " cadastrados no sistema: " + nome.trim());
            }
        }
    }
}
