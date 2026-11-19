package com.translog.frota.domain;

import java.math.BigDecimal;
import java.util.Locale;

/** Dados cadastrais do veículo. A placa é normalizada em maiúsculas. */
public record DadosVeiculo(String placa, String renavam, String chassi, String marca, String modelo,
        int anoFabricacao, TipoVeiculo tipo, OrigemFrota origemFrota, BigDecimal capacidadeMaxKg,
        BigDecimal capacidadeMaxM3, int kmAtual, Integer taraKg, String ufLicenciamento, String tipoRodado,
        String tipoCarroceria) {

    public DadosVeiculo {
        placa = placa.trim().toUpperCase(Locale.ROOT);
        chassi = chassi.trim().toUpperCase(Locale.ROOT);
    }
}
