package com.translog.financeiro.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.financeiro.domain.CalculoDeFaturamento.ItemDeFrete;
import com.translog.financeiro.domain.CalculoDeFaturamento.Totais;

class CalculoDeFaturamentoTest {

    @Test
    void somaFreteEAplicaMultaSobrePedidosAtrasados() {
        List<ItemDeFrete> itens = List.of(
                new ItemDeFrete(1L, "P1", new BigDecimal("100.00"), false),
                new ItemDeFrete(2L, "P2", new BigDecimal("200.00"), true),
                new ItemDeFrete(3L, "P3", new BigDecimal("50.50"), true));

        Totais totais = CalculoDeFaturamento.calcular(itens, new BigDecimal("10"));

        assertThat(totais.valorFrete()).isEqualByComparingTo("350.50");
        assertThat(totais.valorMultaSla()).isEqualByComparingTo("25.05");
        assertThat(totais.valorTotal()).isEqualByComparingTo("325.45");
    }

    @Test
    void semAtrasoZeraMulta() {
        List<ItemDeFrete> itens = List.of(new ItemDeFrete(1L, "P1", new BigDecimal("80.00"), false));

        Totais totais = CalculoDeFaturamento.calcular(itens, new BigDecimal("15"));

        assertThat(totais.valorMultaSla()).isEqualByComparingTo("0.00");
        assertThat(totais.valorTotal()).isEqualByComparingTo("80.00");
    }

    @Test
    void exigeAoMenosUmItem() {
        assertThatThrownBy(() -> CalculoDeFaturamento.calcular(List.of(), BigDecimal.ZERO))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("ao menos um item");
    }

    @Test
    void rejeitaPercentualNegativo() {
        List<ItemDeFrete> itens = List.of(new ItemDeFrete(1L, "P1", BigDecimal.ONE, false));

        assertThatThrownBy(() -> CalculoDeFaturamento.calcular(itens, new BigDecimal("-0.01")))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void rejeitaPercentualAcimaDeCem() {
        List<ItemDeFrete> itens = List.of(new ItemDeFrete(1L, "P1", BigDecimal.TEN, false));

        assertThatThrownBy(() -> CalculoDeFaturamento.calcular(itens, new BigDecimal("100.01")))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("100%");
        assertThat(CalculoDeFaturamento.calcular(itens, new BigDecimal("100"))).isNotNull();
    }
}