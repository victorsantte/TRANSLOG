package com.translog.wms.application;

import java.util.Collection;
import java.util.Set;

/** Interface do WMS para viagens: avarias sem tratamento bloqueiam o fechamento (RN-08). */
public interface AvariasDosPedidos {

    /** Ids dos pedidos, entre os informados, que têm ao menos uma avaria PENDENTE. */
    Set<Long> pedidosComAvariaPendente(Collection<Long> idsPedidos);
}
