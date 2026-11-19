package com.translog.financeiro.domain;

import java.util.List;

/**
 * Escolhe a fatura de um documento (RF-23, coluna {@code documento_fiscal.id_faturamento}).
 * CT-e e NF-e seguem o cliente do pedido. MDF-e, sem pedido, só aponta quando a viagem tem uma única fatura.
 */
public final class VinculoComFatura {

    public record FaturaDaViagem(Long id, Long idCliente) {
    }

    public static Long escolher(Long idPedido, Long idClienteDoPedido, List<FaturaDaViagem> faturas) {
        if (idPedido != null) {
            for (FaturaDaViagem fatura : faturas) {
                if (idClienteDoPedido != null && idClienteDoPedido.equals(fatura.idCliente())) {
                    return fatura.id();
                }
            }
            return null;
        }
        if (faturas.size() == 1) {
            return faturas.get(0).id();
        }
        return null;
    }

    private VinculoComFatura() {
    }
}
