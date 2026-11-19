package com.translog.frota.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.ConflitoException;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.frota.application.FrotaViews.OrdemServicoView;
import com.translog.frota.application.FrotaViews.PecaView;
import com.translog.frota.domain.OrdemServico;
import com.translog.frota.domain.Peca;
import com.translog.frota.domain.Peca.DadosPeca;
import com.translog.frota.domain.PlanoManutencao;
import com.translog.frota.domain.TipoOrdemServico;
import com.translog.frota.domain.Veiculo;
import com.translog.frota.infrastructure.OrdemServicoRepository;
import com.translog.frota.infrastructure.PecaRepository;
import com.translog.frota.infrastructure.VeiculoRepository;
import com.translog.iam.application.UsuarioAtual;

/** Ordens de serviço e estoque de peças (RF-15). */
@Service
@Transactional
public class ManutencaoService {

    private static final DateTimeFormatter DATA_NUMERO = DateTimeFormatter.BASIC_ISO_DATE;

    public record DadosOrdemServico(UUID veiculoId, TipoOrdemServico tipo, String descricao, boolean defeitoCritico,
            Long planoId) {
    }

    private final OrdemServicoRepository ordens;
    private final PecaRepository pecas;
    private final VeiculoRepository veiculos;
    private final Auditor auditor;
    private final UsuarioAtual usuarioAtual;
    private final Clock relogio;

    public ManutencaoService(OrdemServicoRepository ordens, PecaRepository pecas, VeiculoRepository veiculos,
            Auditor auditor, UsuarioAtual usuarioAtual, Clock relogio) {
        this.ordens = ordens;
        this.pecas = pecas;
        this.veiculos = veiculos;
        this.auditor = auditor;
        this.usuarioAtual = usuarioAtual;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Page<OrdemServicoView> listarOrdens(Pageable pageable) {
        return ordens.findAll(pageable).map(OrdemServicoView::de);
    }

    @Transactional(readOnly = true)
    public OrdemServicoView obterOrdem(Long id) {
        return OrdemServicoView.de(buscarOrdem(id));
    }

    public OrdemServicoView abrirOrdem(DadosOrdemServico dados) {
        Veiculo veiculo = veiculos.findByPublicId(dados.veiculoId())
                .orElseThrow(() -> new NaoEncontradoException("Veículo não encontrado"));
        PlanoManutencao plano = dados.planoId() == null ? null
                : veiculo.getPlanos().stream().filter(p -> dados.planoId().equals(p.getId())).findFirst()
                        .orElseThrow(() -> new NaoEncontradoException("Plano não encontrado neste veículo"));
        var veiculoAntes = veiculo.snapshot();
        OrdemServico os = new OrdemServico(gerarNumero(), dados.tipo(), dados.descricao(), dados.defeitoCritico(),
                veiculo, plano, usuarioAtual.exigir().id(), relogio.instant());
        ordens.saveAndFlush(os);
        auditar("ordem_servico", os.getId(), OperacaoAuditoria.CREATE, Map.of(), os.snapshot());
        auditarVeiculo(veiculo, veiculoAntes);
        return OrdemServicoView.de(os);
    }

    public OrdemServicoView iniciarOrdem(Long id) {
        OrdemServico os = buscarOrdem(id);
        var antes = os.snapshot();
        os.iniciar();
        auditar("ordem_servico", id, OperacaoAuditoria.UPDATE, antes, os.snapshot());
        return OrdemServicoView.de(os);
    }

    /** Baixa de peça: decrementa o estoque e registra o item; estoque insuficiente → 422 (RF-15). */
    public OrdemServicoView registrarItem(Long id, Long idPeca, int quantidade) {
        OrdemServico os = buscarOrdem(id);
        Peca peca = buscarPeca(idPeca);
        var osAntes = os.snapshot();
        var pecaAntes = peca.snapshot();
        os.registrarItem(peca, quantidade);
        ordens.flush();
        auditar("ordem_servico", id, OperacaoAuditoria.UPDATE, osAntes, os.snapshot());
        auditar("peca", idPeca, OperacaoAuditoria.UPDATE, pecaAntes, peca.snapshot());
        return OrdemServicoView.de(os);
    }

    public OrdemServicoView concluirOrdem(Long id) {
        OrdemServico os = buscarOrdem(id);
        var antes = os.snapshot();
        var veiculoAntes = os.getVeiculo().snapshot();
        os.concluir(relogio.instant(), LocalDate.now(relogio), existeOutraAberta(os));
        auditar("ordem_servico", id, OperacaoAuditoria.UPDATE, antes, os.snapshot());
        auditarVeiculo(os.getVeiculo(), veiculoAntes);
        return OrdemServicoView.de(os);
    }

    public OrdemServicoView cancelarOrdem(Long id) {
        OrdemServico os = buscarOrdem(id);
        var antes = os.snapshot();
        var veiculoAntes = os.getVeiculo().snapshot();
        os.cancelar(existeOutraAberta(os));
        auditar("ordem_servico", id, OperacaoAuditoria.UPDATE, antes, os.snapshot());
        auditarVeiculo(os.getVeiculo(), veiculoAntes);
        return OrdemServicoView.de(os);
    }

    @Transactional(readOnly = true)
    public Page<PecaView> listarPecas(Pageable pageable) {
        return pecas.findAll(pageable).map(PecaView::de);
    }

    @Transactional(readOnly = true)
    public PecaView obterPeca(Long id) {
        return PecaView.de(buscarPeca(id));
    }

    public PecaView criarPeca(DadosPeca dados) {
        validarCodigoLivre(dados.codigo(), null);
        Peca peca = pecas.saveAndFlush(new Peca(dados));
        auditar("peca", peca.getId(), OperacaoAuditoria.CREATE, Map.of(), peca.snapshot());
        return PecaView.de(peca);
    }

    public PecaView atualizarPeca(Long id, DadosPeca dados) {
        Peca peca = buscarPeca(id);
        validarCodigoLivre(dados.codigo(), id);
        var antes = peca.snapshot();
        peca.atualizar(dados);
        pecas.flush();
        auditar("peca", id, OperacaoAuditoria.UPDATE, antes, peca.snapshot());
        return PecaView.de(peca);
    }

    private boolean existeOutraAberta(OrdemServico os) {
        return ordens.existsByVeiculoIdAndStatusInAndIdNot(os.getVeiculo().getId(), AptidaoVeiculoService.ABERTAS,
                os.getId());
    }

    private String gerarNumero() {
        String data = DATA_NUMERO.format(LocalDate.now(relogio.withZone(ZoneOffset.UTC)));
        String sufixo = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
        return "OS-" + data + "-" + sufixo;
    }

    private OrdemServico buscarOrdem(Long id) {
        return ordens.findById(id).orElseThrow(() -> new NaoEncontradoException("Ordem de serviço não encontrada"));
    }

    private Peca buscarPeca(Long id) {
        return pecas.findById(id).orElseThrow(() -> new NaoEncontradoException("Peça não encontrada"));
    }

    private void validarCodigoLivre(String codigo, Long idAtual) {
        boolean existe = idAtual == null ? pecas.existsByCodigo(codigo) : pecas.existsByCodigoAndIdNot(codigo, idAtual);
        if (existe) {
            throw new ConflitoException("Código de peça já cadastrado");
        }
    }

    private void auditarVeiculo(Veiculo veiculo, Map<String, Object> antes) {
        var depois = veiculo.snapshot();
        if (!depois.equals(antes)) {
            auditar("veiculo", veiculo.getId(), OperacaoAuditoria.UPDATE, antes, depois);
        }
    }

    private void auditar(String entidade, Long id, OperacaoAuditoria operacao, Map<String, Object> antes,
            Map<String, Object> depois) {
        auditor.registrar(new RegistroAuditoria(entidade, id, operacao, antes, depois, null));
    }
}
