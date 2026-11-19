package com.translog.rastreabilidade.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;

/**
 * RN-15. O tempo restante é a fração do prazo total que falta até o prazo limite, de 0 a 100. A carga fica EM_RISCO
 * quando resta menos que o percentual de alerta (exatamente igual ainda é NO_PRAZO) e VIOLADO somente depois do prazo
 * limite (no instante exato do limite ainda não está violado). O percentual é truncado (nunca arredondado para cima),
 * para que um segundo a menos que o limite do alerta já conte como EM_RISCO.
 */
public final class CalculadoraDeSla {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    public static BigDecimal percentualRestante(Instant agora, Instant prazoLimite, Duration prazoTotal) {
        long restante = Duration.between(agora, prazoLimite).toMillis();
        if (restante <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal pct = BigDecimal.valueOf(restante).multiply(CEM).divide(BigDecimal.valueOf(prazoTotal.toMillis()),
                2, RoundingMode.DOWN);
        return pct.min(CEM.setScale(2));
    }

    public static StatusSla avaliar(Instant agora, Instant prazoLimite, BigDecimal percentualRestante,
            BigDecimal percentualAlerta) {
        if (agora.isAfter(prazoLimite)) {
            return StatusSla.VIOLADO;
        }
        if (percentualRestante.compareTo(percentualAlerta) < 0) {
            return StatusSla.EM_RISCO;
        }
        return StatusSla.NO_PRAZO;
    }

    /** Entregue no prazo: a entrega até o instante do prazo limite, inclusive. */
    public static boolean noPrazo(Instant entrega, Instant prazoLimite) {
        return !entrega.isAfter(prazoLimite);
    }

    private CalculadoraDeSla() {
    }
}
