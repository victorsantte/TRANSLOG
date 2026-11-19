package com.translog.viagens.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Interface de viagens para o financeiro: identificação da viagem, pedidos ativos, veículo e motorista. */
public interface ViagensParaFinanceiro {

    /** {@code status} é o nome do StatusViagem; {@code idsPedidos} são os pedidos ativos em ordem de id. */
    record ViagemFinanceira(Long id, UUID publicId, String codigo, String status, BigDecimal distanciaPrevistaKm,
            Instant dataFim, Long idUsuarioCriacao, String placaVeiculo, String nomeMotorista, List<Long> idsPedidos) {
    }

    Optional<ViagemFinanceira> porPublicId(UUID publicId);

    Optional<ViagemFinanceira> porId(Long id);
}
