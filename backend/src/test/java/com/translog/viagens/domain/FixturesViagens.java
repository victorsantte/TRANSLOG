package com.translog.viagens.domain;

import java.math.BigDecimal;
import java.time.Instant;

import com.translog.comum.domain.Localizacao;
import com.translog.comum.domain.TipoCarga;

final class FixturesViagens {

    static final Instant SAIDA = Instant.parse("2026-06-15T08:00:00Z");
    static final Instant AGORA = Instant.parse("2026-06-15T07:00:00Z");
    static final Long CD = 1L;

    static final Localizacao LOCAL_CD = local(1L, 0.0);
    static final Localizacao LOCAL_P = local(2L, 0.1);
    static final Localizacao LOCAL_Q = local(3L, 0.2);
    static final Localizacao LOCAL_R = local(4L, 0.35);

    static final CapacidadeDoVeiculo CAPACIDADE = new CapacidadeDoVeiculo(new BigDecimal("1000"),
            new BigDecimal("10"));

    static Localizacao local(long id, double longitude) {
        return new Localizacao(id, 0.0, longitude);
    }

    static CargaDoPedido carga(long id, TipoCarga tipo, String peso, String volume, Localizacao origem,
            Localizacao destino) {
        return new CargaDoPedido(id, "PT-" + id, CD, tipo, new BigDecimal(peso), new BigDecimal(volume), origem,
                destino);
    }

    static CargaDoPedido seca(long id, String peso, String volume, Localizacao destino) {
        return carga(id, TipoCarga.SECA, peso, volume, LOCAL_CD, destino);
    }

    static Viagem.DadosViagem dados() {
        return new Viagem.DadosViagem(10L, 20L, CD, 30L, SAIDA);
    }

    static Viagem planejar(CargaDoPedido... cargas) {
        return Viagem.planejar("VG-1", dados(), java.util.List.of(cargas), LOCAL_CD, CAPACIDADE, AGORA);
    }

    private FixturesViagens() {
    }
}
