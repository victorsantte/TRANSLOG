package com.translog.viagens.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.translog.comum.domain.RegraDeNegocioException;

/** RN-04: peso e volume somados dos pedidos não podem ultrapassar a capacidade do veículo (igual é permitido). */
public final class CapacidadeDaViagem {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    public record Utilizacao(BigDecimal pesoKg, BigDecimal volumeM3, BigDecimal percentual) {
    }

    public static Utilizacao verificar(Collection<CargaDoPedido> cargas, CapacidadeDoVeiculo capacidade) {
        BigDecimal peso = cargas.stream().map(CargaDoPedido::pesoKg).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal volume = cargas.stream().map(CargaDoPedido::volumeM3).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<String> excessos = new ArrayList<>();
        if (peso.compareTo(capacidade.kg()) > 0) {
            excessos.add("peso total " + peso.toPlainString() + " kg acima de " + capacidade.kg().toPlainString()
                    + " kg");
        }
        if (volume.compareTo(capacidade.m3()) > 0) {
            excessos.add("volume total " + volume.toPlainString() + " m³ acima de "
                    + capacidade.m3().toPlainString() + " m³");
        }
        if (!excessos.isEmpty()) {
            throw new RegraDeNegocioException("Capacidade do veículo excedida (RN-04): " + String.join("; ", excessos));
        }
        return new Utilizacao(peso.setScale(2, RoundingMode.HALF_UP), volume.setScale(3, RoundingMode.HALF_UP),
                percentual(peso, volume, capacidade));
    }

    /** O maior entre o percentual de peso e o de volume, com duas casas. */
    public static BigDecimal percentual(BigDecimal pesoKg, BigDecimal volumeM3, CapacidadeDoVeiculo capacidade) {
        BigDecimal porPeso = pesoKg.multiply(CEM).divide(capacidade.kg(), 2, RoundingMode.HALF_UP);
        BigDecimal porVolume = volumeM3.multiply(CEM).divide(capacidade.m3(), 2, RoundingMode.HALF_UP);
        return porPeso.max(porVolume);
    }

    private CapacidadeDaViagem() {
    }
}
