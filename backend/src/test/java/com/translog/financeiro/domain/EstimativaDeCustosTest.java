package com.translog.financeiro.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.financeiro.domain.EstimativaDeCustos.DieselEstimado;

class EstimativaDeCustosTest {

    @Test
    void estimaLitrosEValorDoDiesel() {
        DieselEstimado d = EstimativaDeCustos.diesel(new BigDecimal("300"), new BigDecimal("10"),
                new BigDecimal("5.50"));

        assertThat(d.litros()).isEqualByComparingTo("30.00");
        assertThat(d.valor()).isEqualByComparingTo("165.00");
    }

    @Test
    void aceitaDistanciaZero() {
        DieselEstimado d = EstimativaDeCustos.diesel(BigDecimal.ZERO, new BigDecimal("8"), new BigDecimal("6"));

        assertThat(d.litros()).isEqualByComparingTo("0.00");
        assertThat(d.valor()).isEqualByComparingTo("0.00");
    }

    @Test
    void validaEntradas() {
        assertThatThrownBy(
                () -> EstimativaDeCustos.diesel(new BigDecimal("-1"), BigDecimal.ONE, BigDecimal.ONE))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(
                () -> EstimativaDeCustos.diesel(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ONE))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(
                () -> EstimativaDeCustos.diesel(BigDecimal.ONE, BigDecimal.ONE, new BigDecimal("-0.01")))
                .isInstanceOf(RegraDeNegocioException.class);
    }
}