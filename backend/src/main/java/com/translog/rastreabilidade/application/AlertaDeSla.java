package com.translog.rastreabilidade.application;

import java.math.BigDecimal;
import java.time.Instant;

import com.translog.rastreabilidade.domain.StatusSla;

/** Evento síncrono (RN-15): o tempo restante do SLA caiu abaixo do percentual de alerta do contrato ou venceu. */
public record AlertaDeSla(Long idPedido, Long idSla, StatusSla status, BigDecimal tempoRestantePct,
        Instant prazoLimite) {
}
