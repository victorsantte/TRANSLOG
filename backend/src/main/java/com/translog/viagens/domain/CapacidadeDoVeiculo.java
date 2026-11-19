package com.translog.viagens.domain;

import java.math.BigDecimal;

/** Capacidade máxima do veículo selecionado (RN-04). */
public record CapacidadeDoVeiculo(BigDecimal kg, BigDecimal m3) {
}
