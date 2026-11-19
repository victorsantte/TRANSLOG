package com.translog.motoristas.domain;

import java.math.BigDecimal;

/** Horas acumuladas na janela vigente e descanso restante, frente aos limites da regra de jornada. */
public record SituacaoJornada(BigDecimal horasDirigidas, BigDecimal horasJornada, BigDecimal limiteHorasDirecao,
        BigDecimal limiteHorasJornada, BigDecimal descansoRestanteHoras) {

    public boolean direcaoExcedida() {
        return horasDirigidas.compareTo(limiteHorasDirecao) > 0;
    }

    public boolean jornadaExcedida() {
        return horasJornada.compareTo(limiteHorasJornada) > 0;
    }

    public boolean emDescanso() {
        return descansoRestanteHoras.signum() > 0;
    }
}
