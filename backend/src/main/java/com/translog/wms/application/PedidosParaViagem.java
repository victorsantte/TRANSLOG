package com.translog.wms.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.translog.comum.domain.Localizacao;
import com.translog.comum.domain.TipoCarga;

/** Interface do WMS para o contexto de viagens: o viagens nunca acessa o repositório de pedidos. */
public interface PedidosParaViagem {

    /** Dados do pedido que a viagem precisa; {@code status} é o nome do StatusPedido. */
    record PedidoParaViagem(Long id, UUID publicId, String numero, Long idCliente, Long idCd, TipoCarga tipoCarga,
            BigDecimal pesoKg, BigDecimal volumeM3, String status, Instant janelaEntregaInicio,
            Instant janelaEntregaFim, Localizacao origem, Localizacao destino) {
    }

    /**
     * Trava os pedidos, exige AGUARDANDO_CONSOLIDACAO e os passa a CONSOLIDADO. Pedido inexistente: 404; já
     * consolidado por outra viagem: 409; cancelado ou em outro status: 422.
     */
    List<PedidoParaViagem> consolidar(List<UUID> publicIds);

    List<PedidoParaViagem> porIds(Collection<Long> ids);

    /** Viagem cancelada: CONSOLIDADO volta a AGUARDANDO_CONSOLIDACAO. */
    void liberarConsolidacao(Collection<Long> ids);

    /** Início da viagem: CONSOLIDADO passa a EM_ROTA. */
    void iniciarRota(Collection<Long> ids);

    /** Ids dos pedidos do cliente, para o filtro de viagens por cliente (RF-11). */
    Set<Long> idsDoCliente(Long idCliente);
}
