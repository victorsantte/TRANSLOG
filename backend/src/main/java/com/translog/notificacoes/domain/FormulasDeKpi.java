package com.translog.notificacoes.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Fórmulas do dashboard (RF-25), em percentual com 4 casas. Rentabilidade = (receita − custo) / receita.
 * Ociosidade = veículos disponíveis / frota. OTIF = entregas no prazo / entregas concluídas. Sem base, o valor é zero.
 */
public final class FormulasDeKpi {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);
    private static final int CASAS = 4;

    public static final String RENTABILIDADE = "rentabilidade_por_rota";
    public static final String OCIOSIDADE = "ociosidade_frota";
    public static final String OTIF = "otif";

    public static BigDecimal rentabilidade(BigDecimal receita, BigDecimal custo) {
        if (receita == null || receita.signum() == 0) {
            return zero();
        }
        BigDecimal custos = custo == null ? BigDecimal.ZERO : custo;
        return receita.subtract(custos).multiply(CEM).divide(receita, CASAS, RoundingMode.HALF_UP);
    }

    public static BigDecimal ociosidade(int totalVeiculos, int disponiveis) {
        if (totalVeiculos <= 0) {
            return zero();
        }
        return BigDecimal.valueOf(disponiveis).multiply(CEM)
                .divide(BigDecimal.valueOf(totalVeiculos), CASAS, RoundingMode.HALF_UP);
    }

    public static BigDecimal otif(int entregasConcluidas, int noPrazo) {
        if (entregasConcluidas <= 0) {
            return zero();
        }
        return BigDecimal.valueOf(noPrazo).multiply(CEM)
                .divide(BigDecimal.valueOf(entregasConcluidas), CASAS, RoundingMode.HALF_UP);
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(CASAS);
    }

    private FormulasDeKpi() {
    }
}
