package com.translog.frota.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.translog.frota.domain.PlanoManutencao.DadosPlano;

final class FixturesFrota {

    static final LocalDate HOJE = LocalDate.of(2026, 6, 15);
    static final Instant AGORA = Instant.parse("2026-06-15T12:00:00Z");

    static DadosVeiculo dados(String placa, OrigemFrota origem, int km) {
        return new DadosVeiculo(placa, "12345678901", "9BWZZZ377VT004251", "Volvo", "FH 540", 2022,
                TipoVeiculo.CAVALO_TRATOR, origem, new BigDecimal("30000"), new BigDecimal("90"), km, 9000, "SP",
                "06", "00");
    }

    static Veiculo veiculo(int km) {
        return new Veiculo(dados("abc1d23", OrigemFrota.PROPRIA, km), null, null);
    }

    static Veiculo veiculo() {
        return veiculo(10000);
    }

    static DadosPlano planoKm(int intervalo) {
        return new DadosPlano("Troca de óleo", CriterioManutencao.KM, intervalo, null, null, null);
    }

    static DadosPlano planoTempo(int dias) {
        return new DadosPlano("Revisão geral", CriterioManutencao.TEMPO, null, dias, null, null);
    }

    static OrdemServico corretiva(Veiculo v, boolean critico) {
        return new OrdemServico("OS-1", TipoOrdemServico.CORRETIVA, "Freio", critico, v, null, 1L, AGORA);
    }

    private FixturesFrota() {
    }
}
