package com.translog.financeiro.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.translog.comum.domain.Validacoes;

/** Estimativa automática de custo (RF-20): diesel pela distância prevista, o consumo médio e o preço do litro. */
public final class EstimativaDeCustos {

    public record DieselEstimado(BigDecimal litros, BigDecimal valor) {
    }

    public static DieselEstimado diesel(BigDecimal distanciaKm, BigDecimal kmPorLitro, BigDecimal precoLitro) {
        Validacoes.naoNegativo(distanciaKm, "Distância");
        Validacoes.positivo(kmPorLitro, "Consumo médio (km por litro)");
        Validacoes.positivo(precoLitro, "Preço do litro");
        BigDecimal litros = distanciaKm.divide(kmPorLitro, 2, RoundingMode.HALF_UP);
        return new DieselEstimado(litros, litros.multiply(precoLitro).setScale(2, RoundingMode.HALF_UP));
    }

    private EstimativaDeCustos() {
    }
}
