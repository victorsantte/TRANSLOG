package com.translog.wms.application;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.translog.comum.domain.Localizacao;

/** Interface do WMS para a rastreabilidade: o contexto nunca acessa o repositório de pedidos. */
public interface PedidosParaRastreabilidade {

    record PedidoRastreavel(Long id, UUID publicId, String numero, Long idCliente, String status,
            Localizacao destino) {
    }

    Optional<PedidoRastreavel> obter(UUID publicId);

    /** Trava o pedido até o fim da transação, serializando ocorrências concorrentes do mesmo pedido. */
    Optional<PedidoRastreavel> bloquear(UUID publicId);

    List<PedidoRastreavel> porIds(Collection<Long> ids);

    /** EM_ROTA para ENTREGUE. */
    void registrarEntrega(Long idPedido, Long idUsuario);

    /** EM_ROTA para AVARIADO; cria a avaria PENDENTE (RN-08) sobre o último lote do pedido. */
    void registrarAvaria(Long idPedido, String descricao, Long idUsuario);

    /** EM_ROTA para DEVOLVIDO. */
    void registrarDevolucao(Long idPedido, Long idUsuario);
}
