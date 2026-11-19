package com.translog.comercial.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

/** Dados de uma viagem/carga para o cálculo do frete. Valor da mercadoria ausente conta como zero. */
public record EntradaFrete(String ufOrigem, String ufDestino, BigDecimal pesoKg, BigDecimal distanciaKm,
        BigDecimal valorMercadoria, LocalDate data) {

    public EntradaFrete {
        ufOrigem = ufOrigem.trim().toUpperCase(Locale.ROOT);
        ufDestino = ufDestino.trim().toUpperCase(Locale.ROOT);
        valorMercadoria = valorMercadoria == null ? BigDecimal.ZERO : valorMercadoria;
    }
}
