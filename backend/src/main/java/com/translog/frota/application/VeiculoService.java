package com.translog.frota.application;

import java.time.Clock;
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
import com.translog.frota.application.ConsultaDocumentosVeiculo.DocumentoConsultado;
import com.translog.frota.application.FrotaViews.ApoliceView;
import com.translog.frota.application.FrotaViews.DocumentoView;
import com.translog.frota.application.FrotaViews.PlanoView;
import com.translog.frota.application.FrotaViews.ResultadoRotina;
import com.translog.frota.application.FrotaViews.VeiculoResumo;
import com.translog.frota.application.FrotaViews.VeiculoView;
import com.translog.frota.domain.ApoliceSeguro.DadosApolice;
import com.translog.frota.domain.DadosVeiculo;
import com.translog.frota.domain.PlanoManutencao.DadosPlano;
import com.translog.frota.domain.ProprietarioVeiculo;
import com.translog.frota.domain.ProprietarioVeiculo.DadosProprietario;
import com.translog.frota.domain.StatusVeiculo;
import com.translog.frota.domain.TipoDocumentoVeiculo;
import com.translog.frota.domain.Veiculo;
import com.translog.frota.infrastructure.ProprietarioRepository;
import com.translog.frota.infrastructure.VeiculoRepository;

/** Cadastro de veículos, documentos, apólices, planos e status (RF-12, RF-13, RF-14). */
@Service
@Transactional
public class VeiculoService {

    private static final String ENTIDADE = "veiculo";

    private final VeiculoRepository veiculos;
    private final ProprietarioRepository proprietarios;
    private final ConsultaDocumentosVeiculo consultaDocumentos;
    private final AptidaoVeiculoService aptidao;
    private final Auditor auditor;
    private final Clock relogio;

    public VeiculoService(VeiculoRepository veiculos, ProprietarioRepository proprietarios,
            ConsultaDocumentosVeiculo consultaDocumentos, AptidaoVeiculoService aptidao, Auditor auditor,
            Clock relogio) {
        this.veiculos = veiculos;
        this.proprietarios = proprietarios;
        this.consultaDocumentos = consultaDocumentos;
        this.aptidao = aptidao;
        this.auditor = auditor;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Page<VeiculoResumo> listar(Pageable pageable) {
        return veiculos.findAll(pageable).map(VeiculoResumo::de);
    }

    @Transactional(readOnly = true)
    public VeiculoView obter(UUID id) {
        return VeiculoView.de(buscar(id));
    }

    public VeiculoView criar(DadosVeiculo dados, DadosProprietario proprietario, UUID acopladoId) {
        validarUnicos(dados, null);
        Veiculo veiculo = new Veiculo(dados, resolverProprietario(proprietario), buscarAcoplado(acopladoId));
        veiculos.saveAndFlush(veiculo);
        auditar(veiculo, OperacaoAuditoria.CREATE, Map.of());
        return VeiculoView.de(veiculo);
    }

    public VeiculoView fiscal(UUID id, Integer tara, String rodado, String carroceria, String rntrc, long versao) {
        Veiculo v = buscar(id);
        var antes = v.snapshot();
        v.editarFiscal(tara, rodado, carroceria, rntrc, versao);
        veiculos.flush();
        auditar(v, OperacaoAuditoria.UPDATE, antes);
        return VeiculoView.de(v);
    }

    public VeiculoView atualizar(UUID id, DadosVeiculo dados, DadosProprietario proprietario, UUID acopladoId) {
        Veiculo veiculo = buscar(id);
        validarUnicos(dados, veiculo.getId());
        var antes = veiculo.snapshot();
        veiculo.atualizar(dados, resolverProprietario(proprietario), buscarAcoplado(acopladoId));
        auditar(veiculo, OperacaoAuditoria.UPDATE, antes);
        return VeiculoView.de(veiculo);
    }

    /** Atualiza o km e recalcula o status dos planos de manutenção do veículo (RF-14). */
    public VeiculoView atualizarKm(UUID id, int km) {
        Veiculo veiculo = buscar(id);
        var antes = veiculo.snapshot();
        veiculo.atualizarKm(km);
        veiculo.recalcularPlanos(LocalDate.now(relogio));
        auditar(veiculo, OperacaoAuditoria.UPDATE, antes);
        return VeiculoView.de(veiculo);
    }

    public VeiculoView bloquear(UUID id, String motivo) {
        return mudarStatus(id, v -> v.bloquear(motivo));
    }

    public VeiculoView liberar(UUID id) {
        return mudarStatus(id, v -> v.liberar(ordensAbertas(v)));
    }

    public VeiculoView inativar(UUID id) {
        return mudarStatus(id, Veiculo::inativar);
    }

    public VeiculoView reativar(UUID id) {
        return mudarStatus(id, Veiculo::reativar);
    }

    public DocumentoView registrarDocumento(UUID id, TipoDocumentoVeiculo tipo, int exercicio,
            LocalDate vencimento) {
        Veiculo veiculo = buscar(id);
        var antes = veiculo.snapshot();
        var documento = veiculo.registrarDocumento(tipo, exercicio, vencimento, LocalDate.now(relogio));
        veiculos.flush();
        auditar(veiculo, OperacaoAuditoria.UPDATE, antes);
        return DocumentoView.de(documento);
    }

    /** Valida a documentação com dados simulados (sem órgão real) e atualiza IPVA e licenciamento. */
    public List<DocumentoView> consultarDocumentos(UUID id) {
        Veiculo veiculo = buscar(id);
        var antes = veiculo.snapshot();
        LocalDate hoje = LocalDate.now(relogio);
        List<DocumentoConsultado> consultados = consultaDocumentos.consultar(veiculo.getPlaca(),
                veiculo.getRenavam());
        List<DocumentoView> atualizados = consultados.stream().map(c -> DocumentoView
                .de(veiculo.registrarDocumento(c.tipo(), c.exercicio(), c.vencimento(), hoje))).toList();
        veiculos.flush();
        auditar(veiculo, OperacaoAuditoria.UPDATE, antes);
        return atualizados;
    }

    public ApoliceView adicionarApolice(UUID id, DadosApolice dados) {
        Veiculo veiculo = buscar(id);
        var apolice = veiculo.adicionarApolice(dados);
        veiculos.flush();
        return ApoliceView.de(apolice);
    }

    public PlanoView adicionarPlano(UUID id, DadosPlano dados) {
        Veiculo veiculo = buscar(id);
        var plano = veiculo.adicionarPlano(dados, LocalDate.now(relogio));
        veiculos.flush();
        return PlanoView.de(plano);
    }

    @Transactional(readOnly = true)
    public List<PlanoView> listarPlanos(UUID id) {
        return buscar(id).getPlanos().stream().map(PlanoView::de).toList();
    }

    @Transactional(readOnly = true)
    public Aptidao aptidao(UUID id) {
        return aptidao.avaliar(buscar(id));
    }

    /** Veículos disponíveis e aptos para alocação (RF-13). */
    @Transactional(readOnly = true)
    public List<VeiculoResumo> aptos() {
        return veiculos.findByStatus(StatusVeiculo.DISPONIVEL).stream()
                .filter(v -> aptidao.avaliar(v).apto()).map(VeiculoResumo::de).toList();
    }

    /** Rotina diária: recalcula a situação dos documentos e o status dos planos de todos os veículos. */
    public ResultadoRotina recalcularSituacoes() {
        LocalDate hoje = LocalDate.now(relogio);
        int documentos = 0;
        int planos = 0;
        for (Veiculo veiculo : veiculos.findAll()) {
            documentos += veiculo.recalcularDocumentos(hoje);
            planos += veiculo.recalcularPlanos(hoje);
        }
        return new ResultadoRotina(documentos, planos);
    }

    private VeiculoView mudarStatus(UUID id, java.util.function.Consumer<Veiculo> mudanca) {
        Veiculo veiculo = buscar(id);
        var antes = veiculo.snapshot();
        mudanca.accept(veiculo);
        auditar(veiculo, OperacaoAuditoria.UPDATE, antes);
        return VeiculoView.de(veiculo);
    }

    private boolean ordensAbertas(Veiculo veiculo) {
        return !aptidao.ordensAbertas(veiculo.getId()).isEmpty();
    }

    private Veiculo buscar(UUID id) {
        return veiculos.findByPublicId(id).orElseThrow(() -> new NaoEncontradoException("Veículo não encontrado"));
    }

    private Veiculo buscarAcoplado(UUID acopladoId) {
        return acopladoId == null ? null : buscar(acopladoId);
    }

    private ProprietarioVeiculo resolverProprietario(DadosProprietario dados) {
        if (dados == null) {
            return null;
        }
        String documento = dados.documento().trim().toUpperCase(java.util.Locale.ROOT);
        return proprietarios.findFirstByDocumento(documento)
                .orElseGet(() -> proprietarios.save(new ProprietarioVeiculo(dados)));
    }

    private void validarUnicos(DadosVeiculo dados, Long idAtual) {
        boolean novo = idAtual == null;
        if (novo ? veiculos.existsByPlaca(dados.placa()) : veiculos.existsByPlacaAndIdNot(dados.placa(), idAtual)) {
            throw new ConflitoException("Placa já cadastrada");
        }
        if (novo ? veiculos.existsByRenavam(dados.renavam())
                : veiculos.existsByRenavamAndIdNot(dados.renavam(), idAtual)) {
            throw new ConflitoException("RENAVAM já cadastrado");
        }
        if (novo ? veiculos.existsByChassi(dados.chassi())
                : veiculos.existsByChassiAndIdNot(dados.chassi(), idAtual)) {
            throw new ConflitoException("Chassi já cadastrado");
        }
    }

    private void auditar(Veiculo veiculo, OperacaoAuditoria operacao, Map<String, Object> antes) {
        veiculos.flush();
        auditor.registrar(new RegistroAuditoria(ENTIDADE, veiculo.getId(), operacao, antes, veiculo.snapshot(), null));
    }
}
