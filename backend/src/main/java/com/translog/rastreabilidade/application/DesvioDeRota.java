package com.translog.rastreabilidade.application;

/** Ocorrência de atraso usada como origem do evento DESVIO_ROTA (não há telemetria). */
public record DesvioDeRota(Long idOcorrencia, Long idPedido, String descricao) {
}
