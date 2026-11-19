package com.translog.wms.application;

/**
 * Evento síncrono: o status do pedido mudou. {@code statusAnterior} é nulo no registro do pedido. A rastreabilidade
 * monta a trilha e o SLA a partir dele.
 */
public record StatusDoPedidoAlterado(Long idPedido, String statusAnterior, String statusNovo, Long idUsuario) {
}
