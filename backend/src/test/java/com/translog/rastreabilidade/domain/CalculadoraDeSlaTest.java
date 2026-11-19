package com.translog.rastreabilidade.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class CalculadoraDeSlaTest {

    private static final Instant INICIO = Instant.parse("2026-06-15T00:00:00Z");
    private static final Duration PRAZO = Duration.ofHours(10);
    private static final Instant LIMITE = INICIO.plus(PRAZO);
    private static final BigDecimal ALERTA = new BigDecimal("20");

    @Test
    void percentualRestanteSegueOTempoQueFalta() {
        assertThat(CalculadoraDeSla.percentualRestante(INICIO, LIMITE, PRAZO)).isEqualByComparingTo("100");
        assertThat(CalculadoraDeSla.percentualRestante(INICIO.plus(Duration.ofHours(5)), LIMITE, PRAZO))
                .isEqualByComparingTo("50");
        assertThat(CalculadoraDeSla.percentualRestante(INICIO.plus(Duration.ofMinutes(9 * 60 + 40)), LIMITE, PRAZO))
                .isEqualByComparingTo("3.33");
    }

    @Test
    void percentualRestanteFicaEntreZeroECem() {
        assertThat(CalculadoraDeSla.percentualRestante(LIMITE, LIMITE, PRAZO)).isEqualByComparingTo("0");
        assertThat(CalculadoraDeSla.percentualRestante(LIMITE.plusSeconds(1), LIMITE, PRAZO))
                .isEqualByComparingTo("0");
        assertThat(CalculadoraDeSla.percentualRestante(INICIO.minusSeconds(60), LIMITE, PRAZO))
                .isEqualByComparingTo("100");
    }

    @Test
    void noPrazoEnquantoRestaIgualOuMaisQueOAlerta() {
        Instant agora = INICIO.plus(Duration.ofHours(8));
        BigDecimal pct = CalculadoraDeSla.percentualRestante(agora, LIMITE, PRAZO);

        assertThat(pct).isEqualByComparingTo("20");
        assertThat(CalculadoraDeSla.avaliar(agora, LIMITE, pct, ALERTA)).isEqualTo(StatusSla.NO_PRAZO);
        assertThat(CalculadoraDeSla.avaliar(INICIO, LIMITE, new BigDecimal("100"), ALERTA))
                .isEqualTo(StatusSla.NO_PRAZO);
    }

    @Test
    void emRiscoQuandoRestaMenosQueOAlerta() {
        Instant agora = INICIO.plus(Duration.ofHours(8)).plusSeconds(1);
        BigDecimal pct = CalculadoraDeSla.percentualRestante(agora, LIMITE, PRAZO);

        assertThat(pct).isLessThan(ALERTA);
        assertThat(CalculadoraDeSla.avaliar(agora, LIMITE, pct, ALERTA)).isEqualTo(StatusSla.EM_RISCO);
    }

    @Test
    void noInstanteExatoDoLimiteAindaNaoEstaViolado() {
        BigDecimal pct = CalculadoraDeSla.percentualRestante(LIMITE, LIMITE, PRAZO);

        assertThat(CalculadoraDeSla.avaliar(LIMITE, LIMITE, pct, ALERTA)).isEqualTo(StatusSla.EM_RISCO);
        assertThat(CalculadoraDeSla.noPrazo(LIMITE, LIMITE)).isTrue();
    }

    @Test
    void violadoDepoisDoLimite() {
        Instant atraso = LIMITE.plusSeconds(1);
        BigDecimal pct = CalculadoraDeSla.percentualRestante(atraso, LIMITE, PRAZO);

        assertThat(CalculadoraDeSla.avaliar(atraso, LIMITE, pct, ALERTA)).isEqualTo(StatusSla.VIOLADO);
        assertThat(CalculadoraDeSla.noPrazo(atraso, LIMITE)).isFalse();
    }

    @Test
    void entregaAntesDoLimiteEstaNoPrazo() {
        assertThat(CalculadoraDeSla.noPrazo(LIMITE.minusSeconds(1), LIMITE)).isTrue();
    }
}
