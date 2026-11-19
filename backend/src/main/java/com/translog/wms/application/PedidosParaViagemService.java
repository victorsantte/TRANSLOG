package com.translog.wms.application;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.NaoEncontradoException;
import com.translog.iam.application.UsuarioAtual;
import com.translog.wms.domain.PedidoTransporte;
import com.translog.wms.infrastructure.PedidoRepository;

/** Implementação, no WMS, da interface usada pelo contexto de viagens. */
@Service
@Transactional
public class PedidosParaViagemService implements PedidosParaViagem {

    private final PedidoRepository pedidos;
    private final UsuarioAtual usuarioAtual;
    private final ApplicationEventPublisher eventos;

    public PedidosParaViagemService(PedidoRepository pedidos, UsuarioAtual usuarioAtual,
            ApplicationEventPublisher eventos) {
        this.pedidos = pedidos;
        this.usuarioAtual = usuarioAtual;
        this.eventos = eventos;
    }

    @Override
    public List<PedidoParaViagem> consolidar(List<UUID> publicIds) {
        Set<UUID> pedidosUnicos = new HashSet<>(publicIds);
        List<PedidoTransporte> encontrados = pedidos.bloquearPorPublicId(pedidosUnicos);
        if (encontrados.size() != pedidosUnicos.size()) {
            Set<UUID> achados = encontrados.stream().map(PedidoTransporte::getPublicId).collect(Collectors.toSet());
            pedidosUnicos.removeAll(achados);
            throw new NaoEncontradoException("Pedido não encontrado: " + pedidosUnicos);
        }
        transitar(encontrados, PedidoTransporte::consolidar);
        pedidos.flush();
        return encontrados.stream().map(PedidosParaViagemService::resumir).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PedidoParaViagem> porIds(Collection<Long> ids) {
        return pedidos.findAllById(ids).stream().sorted(Comparator.comparing(PedidoTransporte::getId))
                .map(PedidosParaViagemService::resumir).toList();
    }

    @Override
    public void liberarConsolidacao(Collection<Long> ids) {
        transitar(pedidos.findAllById(ids), PedidoTransporte::liberarConsolidacao);
    }

    @Override
    public void iniciarRota(Collection<Long> ids) {
        transitar(pedidos.findAllById(ids), PedidoTransporte::iniciarRota);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> idsDoCliente(Long idCliente) {
        return new HashSet<>(pedidos.idsDoCliente(idCliente));
    }

    private void transitar(Collection<PedidoTransporte> alvos, Consumer<PedidoTransporte> transicao) {
        Long idUsuario = usuarioAtual.exigir().id();
        for (PedidoTransporte pedido : alvos) {
            String anterior = pedido.getStatus().name();
            transicao.accept(pedido);
            eventos.publishEvent(new StatusDoPedidoAlterado(pedido.getId(), anterior, pedido.getStatus().name(),
                    idUsuario));
        }
    }

    private static PedidoParaViagem resumir(PedidoTransporte p) {
        return new PedidoParaViagem(p.getId(), p.getPublicId(), p.getNumeroPedido(), p.getIdCliente(), p.getIdCd(),
                p.getTipoCarga(), p.getPesoTotalKg(), p.getVolumeTotalM3(), p.getStatus().name(),
                p.getJanelaEntregaInicio(), p.getJanelaEntregaFim(), p.getOrigem().localizacao(),
                p.getDestino().localizacao());
    }
}
