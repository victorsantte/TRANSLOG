package com.translog.financeiro.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.Validacoes;

/**
 * Totais do faturamento (RF-20): soma do frete dos pedidos cobráveis; a multa de SLA é o percentual do contrato sobre
 * o frete dos pedidos entregues com atraso e abate o valor total.
 */
public final class CalculoDeFaturamento {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    public record ItemDeFrete(Long idPedido, String descricao, BigDecimal valorFrete, boolean atrasado) {
    }

    public record Totais(BigDecimal valorFrete, BigDecimal valorMultaSla, BigDecimal valorTotal) {
    }

    public static Totais calcular(List<ItemDeFrete> itens, BigDecimal percentualMulta) {
        if (itens.isEmpty()) {
            throw new RegraDeNegocioException("O faturamento precisa de ao menos um item");
        }
        Validacoes.naoNegativo(percentualMulta, "Percentual de multa por atraso");
        if (percentualMulta.compareTo(CEM) > 0) {
            throw new RegraDeNegocioException("Percentual de multa por atraso acima de 100%");
        }
        BigDecimal frete = soma(itens.stream().map(ItemDeFrete::valorFrete));
        BigDecimal baseDaMulta = soma(itens.stream().filter(ItemDeFrete::atrasado).map(ItemDeFrete::valorFrete));
        BigDecimal multa = baseDaMulta.multiply(percentualMulta).divide(CEM, 2, RoundingMode.HALF_UP);
        return new Totais(frete, multa, frete.subtract(multa));
    }

    private static BigDecimal soma(java.util.stream.Stream<BigDecimal> valores) {
        return valores.reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
    }

    private CalculoDeFaturamento() {
    }
}
