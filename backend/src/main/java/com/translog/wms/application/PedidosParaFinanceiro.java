package com.translog.wms.application;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Interface do WMS para o financeiro: dados do pedido para faturar e para o espelho fiscal. */
public interface PedidosParaFinanceiro {

    record ParteDoPedido(String papel, String documento, String nome, String cidade, String uf, String cep) {
    }

    /**
     * {@code status} é o nome do StatusPedido; {@code distanciaKm} é a distância em linha reta entre origem e destino;
     * {@code valorMercadoria} é a soma do valor declarado dos itens. As partes são remetente, destinatário e, quando
     * diferente deles, a parte tomadora.
     */
    record PedidoFinanceiro(Long id, UUID publicId, String numero, Long idCliente, String status, String ufOrigem, String ufDestino,
            BigDecimal pesoKg, BigDecimal distanciaKm, BigDecimal valorMercadoria, List<ParteDoPedido> partes) {
    }

    List<PedidoFinanceiro> porIds(Collection<Long> ids);

    Optional<PedidoFinanceiro> porPublicId(UUID publicId);
}
