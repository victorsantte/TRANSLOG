package com.translog.viagens.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Interface de viagens para a rastreabilidade: a viagem do pedido e a viagem em curso do motorista. */
public interface ViagensParaRastreabilidade {

    /** {@code status} é o nome do StatusViagem. */
    record ViagemRef(Long id, UUID publicId, String codigo, String status, Long idMotorista) {
    }

    /** A viagem em curso do motorista com os pedidos ativos na ordem de entrega prevista. */
    record ViagemAtual(ViagemRef viagem, List<Long> idsPedidosEmOrdem) {
    }

    /** Viagem à qual o pedido está vinculado (vínculo ativo), em qualquer status da viagem. */
    Optional<ViagemRef> viagemDoPedido(Long idPedido);

    Optional<ViagemRef> porId(Long idViagem);

    Optional<ViagemRef> porPublicId(UUID idViagem);

    /** Viagem PLANEJADA ou EM_ROTA do motorista. */
    Optional<ViagemAtual> viagemAtualDoMotorista(Long idMotorista);
}
