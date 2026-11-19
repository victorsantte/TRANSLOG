package com.translog.wms.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comercial.application.ConsultaClientes;
import com.translog.comum.application.Auditor;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.iam.application.UsuarioAtual;
import com.translog.wms.application.WmsViews.PedidoResumo;
import com.translog.wms.application.WmsViews.PedidoView;
import com.translog.wms.domain.Endereco.DadosEndereco;
import com.translog.wms.domain.Parte;
import com.translog.wms.domain.Parte.DadosParte;
import com.translog.wms.domain.PedidoTransporte;
import com.translog.wms.domain.PedidoTransporte.DadosPedido;
import com.translog.wms.domain.StatusPedido;
import com.translog.wms.infrastructure.PedidoRepository;

/** Cadastro, edição e cancelamento de pedidos de transporte (RF-05, RF-06, RN-03, RN-09). */
@Service
@Transactional
public class PedidoService {

    private static final String ENTIDADE = "pedido_transporte";

    /** Endereços e partes inline; {@code parteTomadora} só é usada quando o tomador não é remetente nem destinatário. */
    public record Envolvidos(DadosEndereco origem, DadosEndereco destino, DadosParte remetente,
            DadosParte destinatario, DadosParte parteTomadora) {
    }

    private final PedidoRepository pedidos;
    private final CadastroDeEnderecos cadastro;
    private final CentroDistribuicaoService centros;
    private final ConsultaClientes clientes;
    private final Auditor auditor;
    private final UsuarioAtual usuarioAtual;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio;

    public PedidoService(PedidoRepository pedidos, CadastroDeEnderecos cadastro, CentroDistribuicaoService centros,
            ConsultaClientes clientes, Auditor auditor, UsuarioAtual usuarioAtual, ApplicationEventPublisher eventos,
            Clock relogio) {
        this.pedidos = pedidos;
        this.cadastro = cadastro;
        this.centros = centros;
        this.clientes = clientes;
        this.auditor = auditor;
        this.usuarioAtual = usuarioAtual;
        this.eventos = eventos;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Page<PedidoResumo> listar(StatusPedido status, Long idCliente, Pageable pageable) {
        List<Specification<PedidoTransporte>> filtros = new ArrayList<>();
        if (status != null) {
            filtros.add((p, q, cb) -> cb.equal(p.get("status"), status));
        }
        if (idCliente != null) {
            filtros.add((p, q, cb) -> cb.equal(p.get("idCliente"), idCliente));
        }
        return pedidos.findAll(Specification.allOf(filtros), pageable).map(PedidoResumo::de);
    }

    @Transactional(readOnly = true)
    public PedidoView obter(UUID id) {
        return PedidoView.de(buscar(id));
    }

    public PedidoView criar(Long idCliente, Long idCd, DadosPedido dados, Envolvidos envolvidos) {
        clientes.exigirAtivo(idCliente);
        centros.exigirAtivo(idCd);
        PedidoTransporte pedido = new PedidoTransporte(gerarNumero(), idCliente, idCd,
                usuarioAtual.exigir().id(), dados, cadastro.obter(envolvidos.origem()),
                cadastro.obter(envolvidos.destino()), cadastro.obterParte(envolvidos.remetente()),
                cadastro.obterParte(envolvidos.destinatario()), parteTomadora(envolvidos), relogio.instant());
        pedidos.saveAndFlush(pedido);
        eventos.publishEvent(new StatusDoPedidoAlterado(pedido.getId(), null, pedido.getStatus().name(),
                pedido.getIdUsuarioCadastro()));
        auditar(pedido, OperacaoAuditoria.CREATE, Map.of());
        return PedidoView.de(pedido);
    }

    /** RF-06 / RN-03: pedido EM_ROTA (ou já finalizado/cancelado) é recusado pelo domínio. */
    public PedidoView editar(UUID id, DadosPedido dados, Envolvidos envolvidos) {
        PedidoTransporte pedido = buscar(id);
        var antes = pedido.snapshot();
        boolean consolidado = pedido.getStatus() == StatusPedido.CONSOLIDADO;
        pedido.editar(dados, cadastro.obter(envolvidos.origem()), cadastro.obter(envolvidos.destino()),
                cadastro.obterParte(envolvidos.remetente()), cadastro.obterParte(envolvidos.destinatario()),
                parteTomadora(envolvidos), relogio.instant());
        pedidos.saveAndFlush(pedido);
        if (consolidado) {
            eventos.publishEvent(new PedidoAlterado(pedido.getId()));
        }
        auditar(pedido, OperacaoAuditoria.UPDATE, antes);
        return PedidoView.de(pedido);
    }

    /** RN-09: se o pedido estava numa viagem, o evento faz a viagem recalcular a capacidade utilizada. */
    public PedidoView cancelar(UUID id) {
        PedidoTransporte pedido = buscar(id);
        var antes = pedido.snapshot();
        StatusPedido statusAnterior = pedido.getStatus();
        pedido.cancelar();
        pedidos.saveAndFlush(pedido);
        eventos.publishEvent(new StatusDoPedidoAlterado(pedido.getId(), statusAnterior.name(),
                pedido.getStatus().name(), usuarioAtual.exigir().id()));
        eventos.publishEvent(new PedidoCancelado(pedido.getId()));
        auditar(pedido, OperacaoAuditoria.UPDATE, antes);
        return PedidoView.de(pedido);
    }

    private PedidoTransporte buscar(UUID id) {
        return pedidos.findByPublicId(id).orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
    }

    private Parte parteTomadora(Envolvidos e) {
        return e.parteTomadora() == null ? null : cadastro.obterParte(e.parteTomadora());
    }

    private String gerarNumero() {
        String numero;
        do {
            String data = LocalDate.now(relogio.withZone(ZoneOffset.UTC)).toString().replace("-", "");
            String sufixo = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
            numero = "PT-" + data + "-" + sufixo;
        } while (pedidos.existsByNumeroPedido(numero));
        return numero;
    }

    private void auditar(PedidoTransporte pedido, OperacaoAuditoria operacao, Map<String, Object> antes) {
        auditor.registrar(new RegistroAuditoria(ENTIDADE, pedido.getId(), operacao, antes, pedido.snapshot(), null));
    }
}
