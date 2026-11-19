package com.translog.rastreabilidade.application;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comercial.application.ContratosParaSla;
import com.translog.comercial.application.ContratosParaSla.ContratoDeSla;
import com.translog.comum.application.Auditor;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.rastreabilidade.application.RastreabilidadeViews.ResultadoRotinaSla;
import com.translog.rastreabilidade.application.RastreabilidadeViews.SlaView;
import com.translog.rastreabilidade.domain.SlaPedido;
import com.translog.rastreabilidade.domain.StatusSla;
import com.translog.rastreabilidade.infrastructure.SlaRepository;
import com.translog.viagens.application.ViagensParaRastreabilidade;
import com.translog.wms.application.PedidosParaRastreabilidade;
import com.translog.wms.application.PedidosParaRastreabilidade.PedidoRastreavel;
import com.translog.wms.application.StatusDoPedidoAlterado;

/**
 * SLA por pedido (RN-15). Premissa: o relógio começa quando o pedido é consolidado em uma viagem e o prazo vem do
 * contrato vigente do cliente nesse momento; sem contrato vigente, o pedido não tem SLA.
 */
@Service
@Transactional
public class SlaService {

    private static final String ENTIDADE = "sla_acompanhamento";
    private static final Set<String> SAI_DA_VIAGEM = Set.of("AGUARDANDO_CONSOLIDACAO", "CANCELADO");
    private static final Set<String> DESFECHOS = Set.of("ENTREGUE", "AVARIADO", "DEVOLVIDO");
    private static final Set<StatusSla> ACOMPANHADOS = EnumSet.of(StatusSla.NO_PRAZO, StatusSla.EM_RISCO,
            StatusSla.VIOLADO);

    private final SlaRepository slas;
    private final PedidosParaRastreabilidade pedidos;
    private final ContratosParaSla contratos;
    private final ViagensParaRastreabilidade viagens;
    private final AcessoDoMotorista acesso;
    private final Auditor auditor;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio;

    public SlaService(SlaRepository slas, PedidosParaRastreabilidade pedidos, ContratosParaSla contratos,
            ViagensParaRastreabilidade viagens, AcessoDoMotorista acesso, Auditor auditor,
            ApplicationEventPublisher eventos, Clock relogio) {
        this.slas = slas;
        this.pedidos = pedidos;
        this.contratos = contratos;
        this.viagens = viagens;
        this.acesso = acesso;
        this.auditor = auditor;
        this.eventos = eventos;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public SlaView obterDoPedido(UUID pedidoId) {
        PedidoRastreavel pedido = pedidos.obter(pedidoId)
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
        acesso.exigirViagemPropria(viagens.viagemDoPedido(pedido.id()));
        return slas.consultarPorPedido(pedido.id()).map(s -> SlaView.de(s, pedidoId))
                .orElseThrow(() -> new NaoEncontradoException("O pedido não tem SLA em acompanhamento"));
    }

    /** Cria o SLA ao consolidar, descarta ao sair da viagem e conclui no desfecho da carga. */
    public void aoMudarStatus(StatusDoPedidoAlterado alteracao) {
        String novo = alteracao.statusNovo();
        if ("CONSOLIDADO".equals(novo)) {
            criar(alteracao.idPedido());
        } else if (SAI_DA_VIAGEM.contains(novo)) {
            slas.findByIdPedido(alteracao.idPedido()).ifPresent(this::descartar);
        } else if (DESFECHOS.contains(novo)) {
            slas.findByIdPedido(alteracao.idPedido()).ifPresent(sla -> concluir(sla, "ENTREGUE".equals(novo)));
        }
    }

    /** ATRASO registrado: recalcula o SLA do pedido na hora, sem esperar a rotina. */
    public void atualizarDoPedido(Long idPedido) {
        Map<Long, Optional<ContratoDeSla>> cache = new HashMap<>();
        slas.findByIdPedido(idPedido).ifPresent(sla -> recalcular(sla, cache, relogio.instant()));
    }

    /** Rotina agendada: recalcula o tempo restante e o status de todos os SLAs em acompanhamento. */
    public ResultadoRotinaSla recalcularAtivos() {
        Instant agora = relogio.instant();
        Map<Long, Optional<ContratoDeSla>> cache = new HashMap<>();
        List<SlaPedido> ativos = slas.findByStatusInOrderByIdAsc(ACOMPANHADOS);
        int alertas = 0;
        for (SlaPedido sla : ativos) {
            if (recalcular(sla, cache, agora)) {
                alertas++;
            }
        }
        return new ResultadoRotinaSla(ativos.size(), alertas);
    }

    private void criar(Long idPedido) {
        if (slas.findByIdPedido(idPedido).isPresent()) {
            return;
        }
        Instant agora = relogio.instant();
        PedidoRastreavel pedido = pedidos.porIds(List.of(idPedido)).getFirst();
        contratos.vigenteDoCliente(pedido.idCliente(), LocalDate.ofInstant(agora, ZoneOffset.UTC)).ifPresent(c -> {
            SlaPedido sla = slas.saveAndFlush(SlaPedido.iniciar(idPedido, c.idContrato(), agora, c.prazoSlaHoras(),
                    c.percentualAlerta(), agora));
            auditar(sla, OperacaoAuditoria.CREATE, Map.of());
        });
    }

    private void descartar(SlaPedido sla) {
        slas.delete(sla);
        slas.flush();
        auditor.registrar(new RegistroAuditoria(ENTIDADE, sla.getId(), OperacaoAuditoria.DELETE, sla.snapshot(),
                Map.of(), null));
    }

    private void concluir(SlaPedido sla, boolean entregue) {
        var antes = sla.snapshot();
        sla.concluir(relogio.instant(), entregue);
        slas.flush();
        auditar(sla, OperacaoAuditoria.UPDATE, antes);
    }

    private boolean recalcular(SlaPedido sla, Map<Long, Optional<ContratoDeSla>> cache, Instant agora) {
        ContratoDeSla contrato = cache.computeIfAbsent(sla.getIdContrato(), contratos::porId)
                .orElseThrow(() -> new NaoEncontradoException("Contrato do SLA não encontrado"));
        boolean alerta = sla.recalcular(agora, contrato.prazoSlaHoras(), contrato.percentualAlerta());
        slas.flush();
        if (alerta) {
            eventos.publishEvent(new AlertaDeSla(sla.getIdPedido(), sla.getId(), sla.getStatus(),
                    sla.getTempoRestantePct(), sla.getPrazoLimite()));
        }
        return alerta;
    }

    private void auditar(SlaPedido sla, OperacaoAuditoria operacao, Map<String, Object> antes) {
        auditor.registrar(new RegistroAuditoria(ENTIDADE, sla.getId(), operacao, antes, sla.snapshot(), null));
    }
}
