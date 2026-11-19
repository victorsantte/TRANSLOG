package com.translog.wms.application;

/** Evento síncrono: pedido já consolidado foi editado (RF-06); a viagem revalida capacidade e roteiro. */
public record PedidoAlterado(Long idPedido) {
}
