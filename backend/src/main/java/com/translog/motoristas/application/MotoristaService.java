package com.translog.motoristas.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.Aptidao;
import com.translog.comum.domain.ConflitoException;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.iam.application.ConsultaUsuarios;
import com.translog.iam.application.UsuarioAtual;
import com.translog.iam.domain.AcessoAosProprios;
import com.translog.motoristas.application.MotoristaViews.DocumentoMotoristaView;
import com.translog.motoristas.application.MotoristaViews.EscalaDescansoView;
import com.translog.motoristas.application.MotoristaViews.MotoristaResumo;
import com.translog.motoristas.application.MotoristaViews.MotoristaView;
import com.translog.motoristas.application.MotoristaViews.RegistroJornadaView;
import com.translog.motoristas.application.MotoristaViews.ResultadoRotina;
import com.translog.motoristas.application.MotoristaViews.SituacaoJornadaView;
import com.translog.motoristas.domain.DadosDocumentoMotorista;
import com.translog.motoristas.domain.DadosMotorista;
import com.translog.motoristas.domain.EscalaDescanso;
import com.translog.motoristas.domain.Motorista;
import com.translog.motoristas.domain.RegistroJornada;
import com.translog.motoristas.domain.RegraJornada;
import com.translog.motoristas.domain.StatusMotorista;
import com.translog.motoristas.domain.TipoRegistroJornada;
import com.translog.motoristas.infrastructure.EscalaDescansoRepository;
import com.translog.motoristas.infrastructure.MotoristaRepository;
import com.translog.motoristas.infrastructure.RegistroJornadaRepository;
import com.translog.motoristas.infrastructure.RegraJornadaRepository;

/** Cadastro de motoristas, documentos, jornada e descanso (RF-16, RF-17, RF-18). */
@Service
@Transactional
public class MotoristaService {

    private static final String ENTIDADE = "motorista";
    private static final String PERMISSAO_AMPLA = "MOTORISTA_GERENCIAR";

    private final MotoristaRepository motoristas;
    private final RegraJornadaRepository regras;
    private final RegistroJornadaRepository registros;
    private final EscalaDescansoRepository escalas;
    private final ConsultaUsuarios usuarios;
    private final ResolvedorDeViagem viagens;
    private final AptidaoMotoristaService aptidao;
    private final Auditor auditor;
    private final UsuarioAtual usuarioAtual;
    private final Clock relogio;

    public MotoristaService(MotoristaRepository motoristas, RegraJornadaRepository regras,
            RegistroJornadaRepository registros, EscalaDescansoRepository escalas, ConsultaUsuarios usuarios,
            ResolvedorDeViagem viagens, AptidaoMotoristaService aptidao, Auditor auditor, UsuarioAtual usuarioAtual,
            Clock relogio) {
        this.motoristas = motoristas;
        this.regras = regras;
        this.registros = registros;
        this.escalas = escalas;
        this.usuarios = usuarios;
        this.viagens = viagens;
        this.aptidao = aptidao;
        this.auditor = auditor;
        this.usuarioAtual = usuarioAtual;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Page<MotoristaResumo> listar(Pageable pageable) {
        return motoristas.findAll(pageable).map(MotoristaResumo::de);
    }

    /** O gestor vê qualquer motorista; o motorista, somente a própria ficha (NF-02). */
    @Transactional(readOnly = true)
    public MotoristaView obter(UUID id) {
        return MotoristaView.de(buscarComAcesso(id));
    }

    @Transactional(readOnly = true)
    public MotoristaView minhaFicha() {
        Motorista motorista = motoristas.findByIdUsuario(usuarioAtual.exigir().id())
                .orElseThrow(() -> new NaoEncontradoException("Não há motorista vinculado ao seu usuário"));
        return MotoristaView.de(motorista);
    }

    public MotoristaView criar(DadosMotorista dados, Long idUsuario, Long idRegraJornada) {
        validarCpfLivre(dados.cpf(), null);
        if (motoristas.existsByIdUsuario(idUsuario)) {
            throw new ConflitoException("O usuário já está vinculado a outro motorista");
        }
        usuarios.exigirAtivo(idUsuario);
        Motorista motorista = new Motorista(dados, idUsuario, buscarRegra(idRegraJornada), relogio.instant());
        motoristas.saveAndFlush(motorista);
        auditar(motorista, OperacaoAuditoria.CREATE, Map.of());
        return MotoristaView.de(motorista);
    }

    public MotoristaView atualizar(UUID id, DadosMotorista dados, Long idRegraJornada) {
        Motorista motorista = buscar(id);
        validarCpfLivre(dados.cpf(), motorista.getId());
        var antes = motorista.snapshot();
        motorista.atualizar(dados, buscarRegra(idRegraJornada));
        auditar(motorista, OperacaoAuditoria.UPDATE, antes);
        return MotoristaView.de(motorista);
    }

    public MotoristaView marcarInapto(UUID id, String motivo) {
        return mudar(id, m -> m.marcarInapto(motivo));
    }

    public MotoristaView marcarApto(UUID id) {
        return mudar(id, Motorista::marcarApto);
    }

    public MotoristaView inativar(UUID id) {
        return mudar(id, Motorista::inativar);
    }

    public MotoristaView reativar(UUID id) {
        return mudar(id, Motorista::reativar);
    }

    public DocumentoMotoristaView adicionarDocumento(UUID id, DadosDocumentoMotorista dados) {
        Motorista motorista = buscar(id);
        var documento = motorista.adicionarDocumento(dados, LocalDate.now(relogio));
        motoristas.flush();
        auditor.registrar(new RegistroAuditoria("documento_motorista", documento.getId(), OperacaoAuditoria.CREATE,
                Map.of(), documento.snapshot(), null));
        return DocumentoMotoristaView.de(documento);
    }

    /** Dados de CNH: somente perfis autorizados ou o próprio motorista. */
    @Transactional(readOnly = true)
    public List<DocumentoMotoristaView> listarDocumentos(UUID id) {
        return buscarComAcesso(id).getDocumentos().stream().map(DocumentoMotoristaView::de).toList();
    }

    public RegistroJornadaView registrarJornada(UUID id, TipoRegistroJornada tipo, Instant inicio, Instant fim,
            BigDecimal horasDirigidas, UUID viagemId) {
        Motorista motorista = buscar(id);
        Long idViagem = viagens.idPorPublicId(viagemId)
                .orElseThrow(() -> new NaoEncontradoException("Viagem não encontrada"));
        RegistroJornada registro = registros.save(
                new RegistroJornada(motorista, tipo, inicio, fim, horasDirigidas, idViagem));
        return RegistroJornadaView.de(registro);
    }

    public EscalaDescansoView iniciarDescanso(UUID id, Instant inicio) {
        Motorista motorista = buscar(id);
        if (escalas.existsByMotoristaIdAndDataFimDescansoIsNull(motorista.getId())) {
            throw new RegraDeNegocioException("O motorista já tem um descanso em andamento");
        }
        EscalaDescanso escala = escalas.save(new EscalaDescanso(motorista, inicio == null ? relogio.instant() : inicio));
        return EscalaDescansoView.de(escala);
    }

    public EscalaDescansoView encerrarDescanso(UUID id, Long idEscala, Instant fim) {
        Motorista motorista = buscar(id);
        EscalaDescanso escala = escalas.findByIdAndMotoristaId(idEscala, motorista.getId())
                .orElseThrow(() -> new NaoEncontradoException("Descanso não encontrado"));
        escala.encerrar(fim == null ? relogio.instant() : fim, motorista.getRegraJornada().getDescansoMinimoHoras());
        return EscalaDescansoView.de(escala);
    }

    /** Horas acumuladas e descanso restante (RF-18). */
    @Transactional(readOnly = true)
    public SituacaoJornadaView situacaoJornada(UUID id) {
        return SituacaoJornadaView.de(aptidao.situacao(buscarComAcesso(id)));
    }

    @Transactional(readOnly = true)
    public Aptidao aptidao(UUID id) {
        return aptidao.avaliar(buscar(id));
    }

    /** Motoristas ativos e aptos para a seleção na montagem de viagem (RF-16). */
    @Transactional(readOnly = true)
    public List<MotoristaResumo> aptos() {
        return motoristas.findByAtivoTrue().stream()
                .filter(m -> m.getStatus() == StatusMotorista.APTO && aptidao.avaliar(m).apto())
                .map(MotoristaResumo::de).toList();
    }

    @Transactional(readOnly = true)
    public List<MotoristaViews.RegraJornadaView> listarRegras() {
        return regras.findAll().stream().map(MotoristaViews.RegraJornadaView::de).toList();
    }

    public MotoristaViews.RegraJornadaView criarRegra(RegraJornada.DadosRegraJornada dados) {
        return MotoristaViews.RegraJornadaView.de(regras.save(new RegraJornada(dados)));
    }

    public MotoristaViews.RegraJornadaView atualizarRegra(Long id, RegraJornada.DadosRegraJornada dados) {
        RegraJornada regra = regras.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Regra de jornada não encontrada"));
        regra.atualizar(dados);
        return MotoristaViews.RegraJornadaView.de(regra);
    }

    /** Rotina diária: recalcula a situação dos documentos de todos os motoristas. */
    public ResultadoRotina recalcularSituacoes() {
        LocalDate hoje = LocalDate.now(relogio);
        int documentos = motoristas.findAll().stream().mapToInt(m -> m.recalcularDocumentos(hoje)).sum();
        return new ResultadoRotina(documentos);
    }

    private MotoristaView mudar(UUID id, java.util.function.Consumer<Motorista> mudanca) {
        Motorista motorista = buscar(id);
        var antes = motorista.snapshot();
        mudanca.accept(motorista);
        auditar(motorista, OperacaoAuditoria.UPDATE, antes);
        return MotoristaView.de(motorista);
    }

    private Motorista buscar(UUID id) {
        return motoristas.findByPublicId(id).orElseThrow(() -> new NaoEncontradoException("Motorista não encontrado"));
    }

    private Motorista buscarComAcesso(UUID id) {
        Motorista motorista = buscar(id);
        AcessoAosProprios.exigir(usuarioAtual.exigir(), motorista.getIdUsuario(), PERMISSAO_AMPLA);
        return motorista;
    }

    private RegraJornada buscarRegra(Long idRegra) {
        if (idRegra == null) {
            return regras.findFirstByAtivaTrueOrderByVigenciaInicioDescIdDesc()
                    .orElseThrow(() -> new NaoEncontradoException("Nenhuma regra de jornada ativa"));
        }
        return regras.findById(idRegra).orElseThrow(() -> new NaoEncontradoException("Regra de jornada não encontrada"));
    }

    private void validarCpfLivre(String cpf, Long idAtual) {
        boolean existe = idAtual == null ? motoristas.existsByCpf(cpf) : motoristas.existsByCpfAndIdNot(cpf, idAtual);
        if (existe) {
            throw new ConflitoException("CPF já cadastrado");
        }
    }

    private void auditar(Motorista motorista, OperacaoAuditoria operacao, Map<String, Object> antes) {
        motoristas.flush();
        auditor.registrar(new RegistroAuditoria(ENTIDADE, motorista.getId(), operacao, antes, motorista.snapshot(),
                null));
    }

    @Transactional(readOnly = true)
    public List<ConsultaUsuarios.ContaMotorista> contasDisponiveis() {
        var vinculados = motoristas.idsVinculados();
        return usuarios.contasMotoristas().stream().filter(u -> !vinculados.contains(u.id())).toList();
    }

    public record HistoricoJornada(EscalaDescansoView descanso, List<RegistroJornadaView> registros) {
    }

    @Transactional(readOnly = true)
    public HistoricoJornada historico(UUID id) {
        Long interno = buscar(id).getId();
        return new HistoricoJornada(escalas.findFirstByMotoristaIdAndDataFimDescansoIsNull(interno)
                .map(EscalaDescansoView::de).orElse(null),
                registros.findTop30ByMotoristaIdOrderByDataInicioDesc(interno).stream()
                        .map(RegistroJornadaView::de).toList());
    }
}
