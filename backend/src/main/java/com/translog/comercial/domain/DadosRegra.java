package com.translog.comercial.domain;

import java.math.BigDecimal;
import java.util.Locale;

/** Dados de uma regra de precificação. Valores ausentes viram zero; UFs são normalizadas. */
public record DadosRegra(TipoCalculo tipoCalculo, String ufOrigem, String ufDestino, BigDecimal pesoMinKg,
        BigDecimal pesoMaxKg, BigDecimal valorBase, BigDecimal valorPorKm, BigDecimal valorPorKg,
        BigDecimal percentualAdValorem) {

    public DadosRegra {
        ufOrigem = ufOrigem.trim().toUpperCase(Locale.ROOT);
        ufDestino = ufDestino.trim().toUpperCase(Locale.ROOT);
        valorBase = zeroSeNulo(valorBase);
        valorPorKm = zeroSeNulo(valorPorKm);
        valorPorKg = zeroSeNulo(valorPorKg);
        percentualAdValorem = zeroSeNulo(percentualAdValorem);
    }

    private static BigDecimal zeroSeNulo(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }
}
