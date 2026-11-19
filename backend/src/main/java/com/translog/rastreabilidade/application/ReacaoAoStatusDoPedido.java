package com.translog.rastreabilidade.application;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.translog.wms.application.StatusDoPedidoAlterado;

/** Escuta, de forma síncrona e na mesma transação, as mudanças de status publicadas pelo WMS. */
@Component
public class ReacaoAoStatusDoPedido {

    private final TrilhaService trilha;
    private final SlaService sla;

    public ReacaoAoStatusDoPedido(TrilhaService trilha, SlaService sla) {
        this.trilha = trilha;
        this.sla = sla;
    }

    @EventListener
    void statusAlterado(StatusDoPedidoAlterado evento) {
        trilha.registrar(evento);
        sla.aoMudarStatus(evento);
    }
}
