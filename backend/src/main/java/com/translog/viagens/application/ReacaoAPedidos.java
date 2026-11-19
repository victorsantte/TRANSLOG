package com.translog.viagens.application;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.translog.wms.application.PedidoAlterado;
import com.translog.wms.application.PedidoCancelado;

/** Escuta, de forma síncrona e na mesma transação, os eventos de pedido publicados pelo WMS. */
@Component
public class ReacaoAPedidos {

    private final ViagemService viagens;

    public ReacaoAPedidos(ViagemService viagens) {
        this.viagens = viagens;
    }

    @EventListener
    void pedidoCancelado(PedidoCancelado evento) {
        viagens.aoCancelarPedido(evento.idPedido());
    }

    @EventListener
    void pedidoAlterado(PedidoAlterado evento) {
        viagens.aoAlterarPedido(evento.idPedido());
    }
}
