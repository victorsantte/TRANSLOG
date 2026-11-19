package com.translog.rastreabilidade.application;

import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.NaoEncontradoException;
import com.translog.rastreabilidade.application.RastreabilidadeViews.EventoView;
import com.translog.rastreabilidade.domain.EventoRastreamento;
import com.translog.rastreabilidade.infrastructure.EventoRastreamentoRepository;
import com.translog.viagens.application.ViagensParaRastreabilidade;
import com.translog.viagens.application.ViagensParaRastreabilidade.ViagemRef;
import com.translog.wms.application.PedidosParaRastreabilidade;
import com.translog.wms.application.PedidosParaRastreabilidade.PedidoRastreavel;
import com.translog.wms.application.StatusDoPedidoAlterado;

/** Trilha de eventos do pedido (RF-19): um registro por mudança de status, na mesma transação da mudança. */
@Service
@Transactional
public class TrilhaService {

    private final EventoRastreamentoRepository eventos;
    private final PedidosParaRastreabilidade pedidos;
    private final ViagensParaRastreabilidade viagens;
    private final AcessoDoMotorista acesso;
    private final Clock relogio;

    public TrilhaService(EventoRastreamentoRepository eventos, PedidosParaRastreabilidade pedidos,
            ViagensParaRastreabilidade viagens, AcessoDoMotorista acesso, Clock relogio) {
        this.eventos = eventos;
        this.pedidos = pedidos;
        this.viagens = viagens;
        this.acesso = acesso;
        this.relogio = relogio;
    }

    /** A viagem entra na trilha quando o pedido já está vinculado a ela (não na consolidação, que a antecede). */
    public void registrar(StatusDoPedidoAlterado alteracao) {
        Long idViagem = viagens.viagemDoPedido(alteracao.idPedido()).map(ViagemRef::id).orElse(null);
        eventos.save(EventoRastreamento.mudancaDeStatus(alteracao.statusAnterior(), alteracao.statusNovo(),
                alteracao.idPedido(), idViagem, alteracao.idUsuario(), relogio.instant()));
    }

    @Transactional(readOnly = true)
    public List<EventoView> linhaDoTempo(UUID pedidoId) {
        PedidoRastreavel pedido = pedidos.obter(pedidoId)
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
        acesso.exigirViagemPropria(viagens.viagemDoPedido(pedido.id()));
        Map<Long, UUID> publicasDasViagens = new HashMap<>();
        return eventos.findByIdPedidoOrderByDataEventoAscIdAsc(pedido.id()).stream()
                .map(e -> EventoView.de(e, e.getIdViagem() == null ? null
                        : publicasDasViagens.computeIfAbsent(e.getIdViagem(),
                                id -> viagens.porId(id).map(ViagemRef::publicId).orElse(null))))
                .toList();
    }
}
