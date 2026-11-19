package com.translog.rastreabilidade.application;

import java.time.Instant;

import com.translog.rastreabilidade.domain.TipoOcorrencia;

/**
 * Evento síncrono: a carga de um pedido foi entregue, avariada ou devolvida (ocorrência final de RF-19). O
 * faturamento (Etapa 7) usa este evento para decidir quando o frete pode ser cobrado.
 */
public record DesfechoDeCargaRegistrado(Long idOcorrencia, Long idPedido, Long idViagem, Long idCliente,
        TipoOcorrencia tipo, Instant dataOcorrencia) {
}
