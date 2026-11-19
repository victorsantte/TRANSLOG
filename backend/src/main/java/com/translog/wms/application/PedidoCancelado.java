package com.translog.wms.application;

/** Evento síncrono: pedido cancelado antes de EM_ROTA (RN-09); a viagem vinculada recalcula a capacidade. */
public record PedidoCancelado(Long idPedido) {
}
