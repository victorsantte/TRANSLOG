package com.translog.wms.domain;

import java.util.Set;

/** Ciclo de vida do pedido de transporte (RF-05, RF-06, RN-03). */
public enum StatusPedido {
    AGUARDANDO_CONSOLIDACAO, CONSOLIDADO, EM_ROTA, ENTREGUE, AVARIADO, DEVOLVIDO, CANCELADO;

    /** CONSOLIDADO volta a AGUARDANDO_CONSOLIDACAO quando a viagem é cancelada antes de iniciar. */
    public Set<StatusPedido> proximos() {
        return switch (this) {
            case AGUARDANDO_CONSOLIDACAO -> Set.of(CONSOLIDADO, CANCELADO);
            case CONSOLIDADO -> Set.of(AGUARDANDO_CONSOLIDACAO, EM_ROTA, CANCELADO);
            case EM_ROTA -> Set.of(ENTREGUE, AVARIADO, DEVOLVIDO);
            case ENTREGUE, AVARIADO, DEVOLVIDO, CANCELADO -> Set.of();
        };
    }

    public boolean podeIrPara(StatusPedido destino) {
        return proximos().contains(destino);
    }

    /** Edição e cancelamento valem apenas antes de EM_ROTA (RF-06, RN-03). */
    public boolean antesDeEmRota() {
        return this == AGUARDANDO_CONSOLIDACAO || this == CONSOLIDADO;
    }
}
