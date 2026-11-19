package com.translog.comercial.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.translog.comercial.domain.ClienteEmbarcador.DadosCliente;
import com.translog.comercial.domain.ContratoCliente.DadosContrato;

final class FixturesComercial {

    static final LocalDate HOJE = LocalDate.of(2026, 6, 15);

    static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    static DadosRegra regra(TipoCalculo tipo, String origem, String destino, String pesoMin, String pesoMax,
            String base, String km, String kg, String adValorem) {
        return new DadosRegra(tipo, origem, destino, bd(pesoMin), bd(pesoMax), bd(base), bd(km), bd(kg),
                bd(adValorem));
    }

    static DadosRegra regraFixa(String origem, String destino, String pesoMin, String pesoMax, String base) {
        return regra(TipoCalculo.FIXO, origem, destino, pesoMin, pesoMax, base, "0", "0", "0");
    }

    static TabelaFrete tabela(LocalDate inicio, LocalDate fim, boolean ativa, DadosRegra... regras) {
        return new TabelaFrete("Tabela", inicio, fim, ativa, List.of(regras));
    }

    static DadosContrato dadosContrato(LocalDate inicio, LocalDate fim, StatusContrato status) {
        return new DadosContrato("CT-1", inicio, fim, 48, bd("15"), bd("2"), status);
    }

    static DadosCliente dadosCliente() {
        return new DadosCliente("Embarcador SA", "Embarcador", "11222333000181", "contato@emb.com", "1133334444",
                true);
    }

    private FixturesComercial() {
    }
}
