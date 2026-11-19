package com.translog.viagens.application;

import java.util.Map;

import com.translog.viagens.domain.ResultadoFinal;

/** Interface com o contexto de rastreabilidade (Etapa 6): ocorrência final de cada carga da viagem (RN-05). */
public interface OcorrenciasDaViagem {

    /** Para cada pedido da viagem com ocorrência final registrada, o resultado; pedidos sem ocorrência ficam fora. */
    Map<Long, ResultadoFinal> finaisPorPedido(Long idViagem);
}
