package com.translog.comercial.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/** Interface do comercial para o financeiro: frete pela calculadora (RF-04) e multa de atraso do contrato. */
public interface ContratosParaFaturamento {

    /** {@code idTabelaFrete} é a tabela vigente que contém a regra aplicada. */
    record FreteCalculado(BigDecimal valor, Long idTabelaFrete) {
    }

    /** Frete (valor do tipo de cálculo mais ad valorem) com as tabelas vigentes do cliente; 422 sem regra aplicável. */
    FreteCalculado calcularFrete(Long idCliente, String ufOrigem, String ufDestino, BigDecimal pesoKg,
            BigDecimal distanciaKm, BigDecimal valorMercadoria, LocalDate data);

    /** Igual a {@link #calcularFrete}, mas devolve vazio quando não há regra aplicável (usado no espelho fiscal). */
    Optional<FreteCalculado> simularFrete(Long idCliente, String ufOrigem, String ufDestino, BigDecimal pesoKg,
            BigDecimal distanciaKm, BigDecimal valorMercadoria, LocalDate data);

    /** Percentual de multa por atraso do contrato vigente do cliente na data; 422 se não houver contrato vigente. */
    BigDecimal percentualMultaAtraso(Long idCliente, LocalDate data);
}
