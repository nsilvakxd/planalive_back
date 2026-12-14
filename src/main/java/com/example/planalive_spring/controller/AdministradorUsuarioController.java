package com.example.planalive_spring.controller;

import com.example.planalive_spring.dto.NovoUsuarioRequisicao;
import com.example.planalive_spring.dto.UsuarioResposta;
import com.example.planalive_spring.dto.ResponsavelOpcao;
import com.example.planalive_spring.dto.NovaTurmaRequisicao;
import com.example.planalive_spring.dto.SalaAulaOpcao;
import com.example.planalive_spring.dto.AuditoriaResponsavelResposta;
import com.example.planalive_spring.model.*;
import com.example.planalive_spring.model.enums.StatusUsuario;
import com.example.planalive_spring.model.enums.StatusCicloVidaTurma;
import com.example.planalive_spring.repository.UsuarioRepository;
import com.example.planalive_spring.repository.SalaAulaRepository;
import com.example.planalive_spring.repository.AuditoriaVinculoResponsavelRepository;
import com.example.planalive_spring.repository.AuditoriaStatusUsuarioRepository;
import com.example.planalive_spring.repository.VinculoResponsavelTurmaRepository;
import com.example.planalive_spring.dto.VincularResponsavelRequisicao;
import jakarta.transaction.Transactional;
import com.example.planalive_spring.security.PerfilUsuario;
import com.example.planalive_spring.security.PerfilMapper;
import com.example.planalive_spring.service.AcessoTurma;
import com.example.planalive_spring.service.FilaNotificacoes;
import com.example.planalive_spring.repository.NotificacaoRepository;
import com.example.planalive_spring.repository.LeituraComunicadoRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import com.example.planalive_spring.dto.EmailConta;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Locale;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/users")
public class AdministradorUsuarioController {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final SalaAulaRepository salas;
    private final AuditoriaVinculoResponsavelRepository auditoria;
    private final VinculoResponsavelTurmaRepository vinculos;
    private final AuditoriaStatusUsuarioRepository auditoriaStatus;
    private final AcessoTurma acessoTurma;

    private final com.example.planalive_spring.service.RegistroAtividades atividades;
    private final FilaNotificacoes avisos;
    private final NotificacaoRepository notificacoes;
    private final LeituraComunicadoRepository leituras;
    public AdministradorUsuarioController(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, SalaAulaRepository salas, AuditoriaVinculoResponsavelRepository auditoria, VinculoResponsavelTurmaRepository vinculos, AuditoriaStatusUsuarioRepository auditoriaStatus, AcessoTurma acessoTurma, com.example.planalive_spring.service.RegistroAtividades atividades,
                                          FilaNotificacoes avisos, NotificacaoRepository notificacoes, LeituraComunicadoRepository leituras) {
        this.atividades = atividades;
        this.avisos = avisos;
        this.notificacoes = notificacoes;
        this.leituras = leituras;
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.salas = salas;
        this.auditoria = auditoria;
        this.vinculos = vinculos;
        this.auditoriaStatus = auditoriaStatus;
        this.acessoTurma = acessoTurma;
    }

    @GetMapping("/responsaveis")
    @Transactional
    public List<ResponsavelOpcao> listarResponsaveis(Authentication authentication) {
        var turmas = turmasPermitidas(authentication);
        if (turmas == null) {
            return usuarios.findAllByOrderByNomeAsc().stream().filter(Responsavel.class::isInstance)
                    .map(Responsavel.class::cast).map(ResponsavelOpcao::de).toList();
        }
        var porId = new java.util.LinkedHashMap<Long, Responsavel>();
        turmas.forEach(id -> usuarios.findDestinatariosDaTurma(id).forEach(r -> porId.putIfAbsent(r.getId(), r)));
        return porId.values().stream().map(r -> ResponsavelOpcao.de(r, turmas)).toList();
    }

    @GetMapping("/turmas/{id}/responsaveis")
    @Transactional
    public List<ResponsavelOpcao> listarResponsaveisDaTurma(@PathVariable Long id, Authentication auth) {
        var permitidas = turmasPermitidas(auth);
        exigirTurmaPermitida(id, permitidas);
        if (!salas.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Turma não encontrada.");
        return usuarios.findDestinatariosDaTurma(id).stream()
                .map(r -> ResponsavelOpcao.de(r, List.of(id))).toList();
    }

    @GetMapping("/responsaveis/{id}")
    @Transactional
    public ResponsavelOpcao consultarResponsavel(@PathVariable Long id, Authentication auth) {
        var permitidas = turmasPermitidas(auth);
        var responsavel = obterResponsavel(id);
        exigirResponsavelVisivel(id, permitidas);
        return ResponsavelOpcao.de(responsavel, permitidas);
    }

    public record EditarContaRequisicao(@NotBlank @Size(max = 255) String nome,
            @EmailConta String email) {}

    @PutMapping("/responsaveis/{id}")
    @Transactional
    public ResponsavelOpcao editarResponsavel(@PathVariable Long id,
            @Valid @RequestBody EditarContaRequisicao req, Authentication auth) {
        bloquearUsuario(id);
        var permitidas = turmasPermitidas(auth);
        exigirResponsavelVisivel(id, permitidas);
        if (permitidas != null && salas.findSalasDoResponsavel(id).stream().anyMatch(s -> !permitidas.contains(s.getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente o administrador pode editar uma conta vinculada a turmas fora do seu escopo.");
        }
        var responsavel = obterResponsavel(id);
        atualizarDadosDaConta(responsavel, req);
        atividades.registrar(null,"RESP_CONTA",id,"Conta de responsável");
        return ResponsavelOpcao.de(responsavel, permitidas);
    }

    private Responsavel obterResponsavel(Long id) {
        return usuarios.findById(id).filter(u -> !u.excluido()).filter(Responsavel.class::isInstance).map(Responsavel.class::cast)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Responsável cadastrado não encontrado."));
    }

    private void exigirResponsavelVisivel(Long id, List<Long> permitidas) {
        if (permitidas != null && salas.findSalasDoResponsavel(id).stream().noneMatch(s -> permitidas.contains(s.getId()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Responsável cadastrado não encontrado.");
        }
    }

    private void bloquearUsuario(Long id) {
        usuarios.bloquearParaAtualizacao(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conta não encontrada."));
    }

    @GetMapping("/auditoria-responsaveis")
    @Transactional
    public List<AuditoriaResponsavelResposta> auditoriaResponsaveis(Authentication authentication) {
        var turmas = turmasPermitidas(authentication);
        if (turmas != null && turmas.isEmpty()) return List.of();
        return (turmas == null ? auditoria.findAllByOrderByCriadoEmDesc()
                : auditoria.findByTurmaIdInOrderByCriadoEmDesc(turmas))
                .stream().map(AuditoriaResponsavelResposta::de).toList();
    }

    private List<Long> turmasPermitidas(Authentication authentication) {
        var usuario = usuarios.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        if (PerfilMapper.perfil(usuario) == PerfilUsuario.ADMIN) return null;
        return acessoTurma.listar(usuario).stream().map(SalaAula::getId).toList();
    }

    public record ResponsavelRequisicao(@NotBlank String nome, @NotBlank @EmailConta String email,
            @NotBlank @Size(min = 8, max = 100) String senha, @NotNull Long turmaId, @NotBlank @Size(max = 255) String aluno) {}

    @PostMapping("/responsaveis")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ResponsavelOpcao cadastrarResponsavel(@Valid @RequestBody ResponsavelRequisicao req, Authentication auth) {
        var turmas = turmasPermitidas(auth);
        var sala = turmaParaVinculo(req.turmaId(), turmas);
        var conta = criar(new NovoUsuarioRequisicao(req.nome(), req.email(), req.senha(), PerfilUsuario.RESPONSAVEL.name(), null, null, null));
        var responsavel = (Responsavel) usuarios.findById(conta.id()).orElseThrow();
        return vincular(responsavel, sala, req.aluno(), auth.getName(), turmas);
    }

    @PostMapping("/turmas")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public SalaAulaOpcao criarTurma(@Valid @RequestBody NovaTurmaRequisicao requisicao) {
        bloquearUsuario(requisicao.titularId());
        return salvarTurma(new SalaAula(), requisicao);
    }

    @PutMapping("/turmas/{id}")
    @Transactional
    public SalaAulaOpcao editarTurma(@PathVariable Long id, @Valid @RequestBody NovaTurmaRequisicao requisicao) {
        bloquearUsuario(requisicao.titularId());
        return salvarTurma(turmaParaVinculo(id, null), requisicao);
    }

    @DeleteMapping("/turmas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void excluirTurma(@PathVariable Long id) {
        var sala = turmaParaVinculo(id, null);
        if (sala.getAcervoColaborativo() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A turma possui um acervo vinculado.");
        }
        atividades.registrar(sala,"TURMA_EXCLUIR",id,sala.getNome());
        salas.excluirSemCascata(id);
    }

    private SalaAulaOpcao salvarTurma(SalaAula sala, NovaTurmaRequisicao requisicao) {
        String nome = requisicao.nome().trim();
        if (sala.getId() == null ? salas.existsByNomeIgnoreCase(nome)
                : salas.existsByNomeIgnoreCaseAndIdNot(nome, sala.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma turma com esse nome.");
        }
        if (requisicao.fimLetivo().isBefore(requisicao.inicioLetivo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O fim do período letivo deve ocorrer a partir da data de início.");
        }
        sala.setNome(nome);
        sala.setUnidadeEscolar(requisicao.unidadeEscolar() == null ? "" : requisicao.unidadeEscolar().trim());
        var hoje = LocalDate.now();
        var status = requisicao.statusCicloVida() != null ? requisicao.statusCicloVida() : sala.getStatusCicloVida();
        if (status == null) {
            status = hoje.isBefore(requisicao.inicioLetivo()) ? StatusCicloVidaTurma.PLANEJADA
                    : hoje.isAfter(requisicao.fimLetivo()) ? StatusCicloVidaTurma.ENCERRADA : StatusCicloVidaTurma.ATIVA;
        }
        boolean manterTitularInativo = status != StatusCicloVidaTurma.ATIVA
                && sala.getTitular() != null && requisicao.titularId().equals(sala.getTitular().getId());
        TitularDocente titular = usuarios.findById(requisicao.titularId()).filter(TitularDocente.class::isInstance)
                .map(TitularDocente.class::cast)
                .filter(docente -> manterTitularInativo || docente.getStatus() == StatusUsuario.ATIVO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione um docente titular ativo."));
        var titularAnterior = sala.getTitular();
        boolean novoTitular = titularAnterior == null || !titularAnterior.getId().equals(titular.getId());
        if (titularAnterior != null && novoTitular) {
            sala.getLeitoresAcervo().clear();
            avisos.paraUsuario("TITULARIDADE_REVOGADA", titularAnterior.getId(), sala,
                    "Titularidade encerrada: " + nome, "A turma passou a ter outro docente titular.");
        }
        sala.setTitular(titular);
        sala.setInicioLetivo(requisicao.inicioLetivo());
        sala.setFimLetivo(requisicao.fimLetivo());
        sala.setStatusCicloVida(status);
        boolean nova = sala.getId()==null;
        salas.save(sala);
        atividades.registrar(sala,nova ? "TURMA_CRIAR" : "TURMA_EDITAR",sala.getId(),"Titular · "+titular.getNome());
        if (novoTitular) avisos.paraUsuario("TITULARIDADE_CONCEDIDA", titular.getId(), sala,
                "Você é titular da turma " + nome, "A turma já aparece em Minhas Turmas e no seu acervo.");
        return SalaAulaOpcao.de(sala);
    }

    @PutMapping("/responsaveis/{responsavelId}/turmas/{turmaId}")
    @Transactional
    public ResponsavelOpcao vincularResponsavel(@PathVariable Long responsavelId, @PathVariable Long turmaId, @Valid @RequestBody VincularResponsavelRequisicao requisicao, Authentication authentication) {
        var turmas = turmasPermitidas(authentication);
        bloquearUsuario(responsavelId);
        var sala = turmaParaVinculo(turmaId, turmas);
        Responsavel responsavel = obterResponsavel(responsavelId);
        exigirResponsavelVisivel(responsavelId, turmas);
        return vincular(responsavel, sala, requisicao.aluno(), authentication.getName(), turmas);
    }

    private SalaAula turmaParaVinculo(Long turmaId, List<Long> turmasPermitidas) {
        exigirTurmaPermitida(turmaId, turmasPermitidas);
        return salas.bloquearParaVinculo(turmaId).flatMap(salas::findById)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turma cadastrada não encontrada."));
    }

    private void exigirTurmaPermitida(Long turmaId, List<Long> turmasPermitidas) {
        if (turmasPermitidas != null && !turmasPermitidas.contains(turmaId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Turma fora do seu perfil.");
        }
    }

    @PutMapping("/responsaveis/{responsavelId}/turmas/{turmaId}/vinculos/{vinculoId}")
    @Transactional
    public ResponsavelOpcao editarAluno(@PathVariable Long responsavelId, @PathVariable Long turmaId,
            @PathVariable Long vinculoId, @Valid @RequestBody VincularResponsavelRequisicao req, Authentication auth) {
        var permitidas = turmasPermitidas(auth);
        bloquearUsuario(responsavelId);
        var sala = turmaParaVinculo(turmaId, permitidas);
        var vinculo = obterVinculo(vinculoId, responsavelId, turmaId);
        var aluno = req.aluno().trim();
        if (vinculos.findByResponsavel_IdAndTurma_IdAndAlunoNomeIgnoreCase(responsavelId, turmaId, aluno)
                .filter(duplicado -> !duplicado.getId().equals(vinculoId)).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esse aluno já está vinculado a este responsável na turma.");
        }
        var responsavel = obterResponsavel(responsavelId);
        if (!vinculo.getAlunoNome().equals(aluno)) {
            registrarVinculo(responsavel, sala, aluno, auth.getName(), "EDITADO");
            vinculo.setAlunoNome(aluno);
        }
        return ResponsavelOpcao.de(responsavel, permitidas);
    }

    @DeleteMapping({"/responsaveis/{responsavelId}/turmas/{turmaId}/vinculos/{vinculoId}",
            "/responsaveis/{responsavelId}/turmas/{turmaId}"})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void desvincular(@PathVariable Long responsavelId, @PathVariable Long turmaId,
            @PathVariable(required = false) Long vinculoId, Authentication auth) {
        var permitidas = turmasPermitidas(auth);
        bloquearUsuario(responsavelId);
        var sala = turmaParaVinculo(turmaId, permitidas);
        var responsavel = obterResponsavel(responsavelId);
        var selecionados = vinculoId == null ? vinculos.findByResponsavel_IdAndTurma_Id(responsavelId, turmaId)
                : List.of(obterVinculo(vinculoId, responsavelId, turmaId));
        for (var vinculo : selecionados) {
            registrarVinculo(responsavel, sala, vinculo.getAlunoNome(), auth.getName(), "REMOVIDO");
            responsavel.getVinculosTurma().removeIf(v -> v.getId().equals(vinculo.getId()));
            vinculos.delete(vinculo);
            avisos.paraUsuario("VINCULO_REVOGADO", responsavelId, sala, "Vínculo encerrado: " + sala.getNome(),
                    "O acompanhamento de " + vinculo.getAlunoNome() + " nesta turma foi encerrado pela escola.");
        }
        if (responsavel.getVinculosTurma().stream().noneMatch(v -> v.getTurma().getId().equals(turmaId))) {
            if (sala.getResponsaveis().removeIf(r -> r.getId().equals(responsavelId)) && selecionados.isEmpty()) {
                registrarVinculo(responsavel, sala, "", auth.getName(), "REMOVIDO");
                avisos.paraUsuario("VINCULO_REVOGADO", responsavelId, sala, "Vínculo encerrado: " + sala.getNome(),
                        "O acompanhamento desta turma foi encerrado pela escola.");
            }
            responsavel.getSalasAcompanhadas().removeIf(s -> s.getId().equals(turmaId));
        }
    }

    private VinculoResponsavelTurma obterVinculo(Long id, Long responsavelId, Long turmaId) {
        return vinculos.findByIdAndResponsavel_IdAndTurma_Id(id, responsavelId, turmaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vínculo de aluno não encontrado nesta turma."));
    }

    private void registrarVinculo(Responsavel responsavel, SalaAula sala, String aluno, String operador, String acao) {
        var evento = new AuditoriaVinculoResponsavel(responsavel.getId(), responsavel.getNome(),
                sala.getId(), sala.getNome(), aluno, operador);
        evento.setAcao(acao);
        auditoria.save(evento);
        atividades.registrar(sala,"RESP_"+acao,responsavel.getId(),"Vínculo de responsável");
    }

    private ResponsavelOpcao vincular(Responsavel responsavel, SalaAula sala, String alunoInformado,
                                      String operador, List<Long> turmasPermitidas) {
        Long responsavelId = responsavel.getId();
        Long turmaId = sala.getId();
        String aluno = alunoInformado.trim();
        if (aluno.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe o aluno vinculado ao responsável.");
        boolean novoVinculo = vinculos.findByResponsavel_IdAndTurma_IdAndAlunoNomeIgnoreCase(responsavelId, turmaId, aluno).isEmpty();
        if (novoVinculo) {
            var vinculo = vinculos.save(new VinculoResponsavelTurma(responsavel, sala, aluno, operador));
            if (responsavel.getVinculosTurma().stream().noneMatch(v -> v.getId().equals(vinculo.getId()))) {
                responsavel.getVinculosTurma().add(vinculo);
            }
            registrarVinculo(responsavel, sala, aluno, operador, "VINCULADO");
            avisos.paraUsuario("VINCULO_CONCEDIDO", responsavelId, sala, "Acompanhamento liberado: " + sala.getNome(),
                    "Você passa a receber os comunicados e os planos publicados da turma de " + aluno + ".");
        }
        if (sala.getResponsaveis().stream().noneMatch(r -> r.getId().equals(responsavelId))) {
            sala.getResponsaveis().add(responsavel);
            if (responsavel.getSalasAcompanhadas().stream().noneMatch(s -> s.getId().equals(turmaId))) {
                responsavel.getSalasAcompanhadas().add(sala);
            }
            salas.save(sala);
        }
        return ResponsavelOpcao.de(responsavel, turmasPermitidas);
    }

    @GetMapping
    public List<UsuarioResposta> listar() {
        return usuarios.findAllByOrderByNomeAsc().stream().map(UsuarioResposta::de).toList();
    }

    @GetMapping("/{id}/historico-status")
    public List<AuditoriaStatusUsuario> historicoStatus(@PathVariable Long id) {
        return auditoriaStatus.findByUsuarioIdOrderByOcorridoEmDescIdDesc(id);
    }

    public record Vigencia(@NotNull LocalDate inicio, @NotNull LocalDate fim) {}

    @PutMapping("/{id}/vigencia")
    @Transactional
    public UsuarioResposta vigencia(@PathVariable Long id, @Valid @RequestBody Vigencia periodo) {
        if (periodo.fim().isBefore(periodo.inicio()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Período de substituição inválido.");
        bloquearUsuario(id);
        var sub = usuarios.findById(id).filter(u -> !u.excluido()).filter(SubstitutoDocente.class::isInstance)
                .map(SubstitutoDocente.class::cast)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!periodo.inicio().equals(sub.getDataInicioVigencia()) || !periodo.fim().equals(sub.getDataFimVigencia())) {
            sub.setDataInicioVigencia(periodo.inicio());
            sub.setDataFimVigencia(periodo.fim());
            atividades.registrar(sub.getSalaAula(),"SUB_VIGENCIA",id,sub.getNome()+" · "+periodo.inicio()+" a "+periodo.fim());
            if (sub.getSalaAula() != null) avisarSubstituicao(sub);
            sub.revogarSessoes();
        }
        return UsuarioResposta.de(sub);
    }

    public record StatusRequisicao(@NotNull StatusUsuario status) {}

    @PutMapping("/{id}/status")
    @Transactional
    public UsuarioResposta atualizarStatus(@PathVariable Long id,
            @Valid @RequestBody StatusRequisicao req, Authentication authentication) {
        var usuario = usuarios.bloquearParaAtualizacao(id).flatMap(usuarios::findById)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (usuario.getEmail().equalsIgnoreCase(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sua conta administrativa deve permanecer ativa.");
        }
        if (req.status() == StatusUsuario.EXCLUIDO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a exclusão de conta para remover o acesso definitivamente.");
        }
        if (usuario.getStatus() != req.status()) {
            if (req.status() != StatusUsuario.ATIVO) exigirSemTurmaAtiva(usuario);
            usuario.revogarSessoes();
            auditoriaStatus.save(new AuditoriaStatusUsuario(usuario.getId(), usuario.getStatus(), req.status(), authentication.getName()));
            usuario.setStatus(req.status());
            atividades.registrar(null,"CONTA_STATUS",id,"Situação · "+req.status().name());
        }
        return UsuarioResposta.de(usuario);
    }

    @PutMapping("/{id}")
    @Transactional
    public UsuarioResposta editarDocente(@PathVariable Long id, @Valid @RequestBody EditarContaRequisicao req) {
        bloquearUsuario(id);
        var docente = usuarios.findById(id).filter(u -> !u.excluido()).filter(Docente.class::isInstance)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Docente não encontrado."));
        atualizarDadosDaConta(docente, req);
        atividades.registrar(null,"DOCENTE_EDITAR",id,docente.getNome());
        return UsuarioResposta.de(docente);
    }

    private void atualizarDadosDaConta(Usuario usuario, EditarContaRequisicao req) {
        if (req.email() != null) {
            var email = req.email().trim().toLowerCase(Locale.ROOT);
            if (email.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe o e-mail da conta.");
            if (usuarios.findByEmailIgnoreCase(email).filter(conta -> !conta.getId().equals(usuario.getId())).isPresent()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma conta com esse e-mail.");
            }
            if (!email.equalsIgnoreCase(usuario.getEmail())) usuario.revogarSessoes();
            usuario.setEmail(email);
        }
        usuario.setNome(req.nome().trim());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void excluirConta(@PathVariable Long id, Authentication authentication) {
        bloquearUsuario(id);
        var usuario = usuarios.findById(id).orElseThrow();
        if (usuario instanceof Administrador) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Contas administrativas não são removidas por esta tela.");
        exigirSemTurmaAtiva(usuario);
        if (usuario instanceof Responsavel && !salas.findSalasDoResponsavel(id).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Remova os vínculos do responsável antes de excluir a conta.");
        }
        if (usuario instanceof Docente docente && docente.getAcervoPessoal() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O docente possui um acervo vinculado.");
        }
        atividades.registrar(null,"CONTA_EXCLUIR",id,usuario instanceof Docente ? "Conta docente" : "Conta de responsável");
        notificacoes.removerDoUsuario(id);
        leituras.removerDoUsuario(id);
        auditoriaStatus.save(new AuditoriaStatusUsuario(usuario.getId(), usuario.getStatus(), StatusUsuario.EXCLUIDO,
                authentication.getName()));
        usuario.excluirLogicamente(java.time.LocalDateTime.now());
    }

    private void exigirSemTurmaAtiva(Usuario usuario) {
        if (usuario instanceof TitularDocente titular) {
            salas.findAllByTitular_Id(titular.getId()).forEach(this::exigirTurmaInativa);
            return;
        }
        SalaAula sala = switch (usuario) {
            case AuxiliarDocente auxiliar -> auxiliar.getSalaAula();
            case SubstitutoDocente substituto -> substituto.getSalaAula();
            default -> null;
        };
        exigirTurmaInativa(sala);
    }

    private void exigirTurmaInativa(SalaAula sala) {
        if (sala == null) return;
        var hoje = LocalDate.now();
        boolean ativa = sala.getStatusCicloVida() != null
                ? sala.getStatusCicloVida() == StatusCicloVidaTurma.ATIVA
                : sala.getInicioLetivo() == null || sala.getFimLetivo() == null
                    || !hoje.isBefore(sala.getInicioLetivo()) && !hoje.isAfter(sala.getFimLetivo());
        if (ativa) throw new ResponseStatusException(HttpStatus.CONFLICT, "O docente está vinculado à turma ativa " + sala.getNome() + ".");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<java.util.Map<String, String>> responderErro(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(java.util.Map.of("message", ex.getReason() == null ? "Operação indisponível." : ex.getReason()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<java.util.Map<String, String>> responderConflito() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(java.util.Map.of("message", "A operação conflita com um registro existente. Verifique os vínculos e as chaves únicas."));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UsuarioResposta criar(@Valid @RequestBody NovoUsuarioRequisicao requisicao) {
        String email = requisicao.email().trim().toLowerCase(Locale.ROOT);
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma conta com esse e-mail.");
        }

        PerfilUsuario perfil;
        try {
            perfil = PerfilUsuario.valueOf(requisicao.perfil().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Perfil de usuário inválido.");
        }

        Usuario usuario = switch (perfil) {
            case ADMIN -> new Administrador();
            case DOCENTE_TITULAR -> new TitularDocente();
            case DOCENTE_AUXILIAR -> new AuxiliarDocente();
            case DOCENTE_SUBSTITUTO -> new SubstitutoDocente();
            case RESPONSAVEL -> new Responsavel();
        };
        if (usuario instanceof SubstitutoDocente substituto) {
            var inicio = requisicao.dataInicioVigencia();
            var fim = requisicao.dataFimVigencia();
            if (requisicao.salaAulaId() == null || inicio == null || fim == null || fim.isBefore(inicio)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Selecione a turma e um período de atuação válido para o substituto.");
            }
            substituto.setSalaAula(turmaParaVinculo(requisicao.salaAulaId(), null));
            substituto.setDataInicioVigencia(inicio);
            substituto.setDataFimVigencia(fim);
        }
        usuario.setNome(requisicao.nome().trim());
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(requisicao.senha()));
        usuario.setStatus(StatusUsuario.ATIVO);
        usuarios.save(usuario);
        if (usuario instanceof SubstitutoDocente sub) {
            atividades.registrar(sub.getSalaAula(),"SUB_VINCULAR",sub.getId(),sub.getNome()+" · "+sub.getDataInicioVigencia()+" a "+sub.getDataFimVigencia());
            avisarSubstituicao(sub);
        } else if (usuario instanceof Docente)
            atividades.registrar(null,"DOCENTE_CRIAR",usuario.getId(),usuario.getNome());
        return UsuarioResposta.de(usuario);
    }

    private void avisarSubstituicao(SubstitutoDocente sub) {
        var formato = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        avisos.paraUsuario("SUBSTITUICAO_DEFINIDA", sub.getId(), sub.getSalaAula(),
                "Substituição na turma " + sub.getSalaAula().getNome(),
                "Período de atuação: " + sub.getDataInicioVigencia().format(formato) + " a "
                        + sub.getDataFimVigencia().format(formato) + ".");
    }
}
