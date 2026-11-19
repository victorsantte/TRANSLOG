package com.translog.financeiro.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.financeiro.domain.GatilhoDeFaturamento.Decisao;
import com.translog.financeiro.domain.GatilhoDeFaturamento.PedidoNaViagem;

class GatilhoDeFaturamentoTest {

    @Test
    void listaVaziaNegaFaturamento() {
        Decisao d = GatilhoDeFaturamento.avaliar(List.of());

        assertThat(d.gerar()).isFalse();
        assertThat(d.motivo()).contains("não tem pedidos");
        assertThat(d.cobraveis()).isEmpty();
    }

    @Test
    void statusNaoDefinitivoImpedeFaturamento() {
        Decisao d = GatilhoDeFaturamento.avaliar(List.of(new PedidoNaViagem(1L, "PED-1", "EM_ROTA")));

        assertThat(d.gerar()).isFalse();
        assertThat(d.motivo()).contains("PED-1").contains("definitivo");
    }

    @Test
    void entregueGeraCobranca() {
        Decisao d = GatilhoDeFaturamento.avaliar(List.of(new PedidoNaViagem(1L, "PED-1", "ENTREGUE")));

        assertThat(d.gerar()).isTrue();
        assertThat(d.cobraveis()).hasSize(1);
        assertThat(d.semCobranca()).isEmpty();
        assertThat(d.motivo()).isEmpty();
    }

    @Test
    void devolvidoGeraCobranca() {
        Decisao d = GatilhoDeFaturamento.avaliar(List.of(new PedidoNaViagem(2L, "PED-2", "DEVOLVIDO")));

        assertThat(d.gerar()).isTrue();
        assertThat(d.cobraveis().get(0).status()).isEqualTo("DEVOLVIDO");
    }

    @Test
    void apenasAvariadoNaoGeraCobrancaAutomatica() {
        Decisao d = GatilhoDeFaturamento.avaliar(List.of(new PedidoNaViagem(3L, "PED-3", "AVARIADO")));

        assertThat(d.gerar()).isFalse();
        assertThat(d.cobraveis()).isEmpty();
        assertThat(d.semCobranca()).hasSize(1);
        assertThat(d.motivo()).contains("AVARIADOS");
    }

    @Test
    void misturaDefinitivosCobraSoEntregueEDevolvido() {
        List<PedidoNaViagem> pedidos = List.of(
                new PedidoNaViagem(1L, "P-A", "ENTREGUE"),
                new PedidoNaViagem(2L, "P-B", "DEVOLVIDO"),
                new PedidoNaViagem(3L, "P-C", "AVARIADO"));

        Decisao d = GatilhoDeFaturamento.avaliar(pedidos);

        assertThat(d.gerar()).isTrue();
        assertThat(d.cobraveis()).hasSize(2);
        assertThat(d.semCobranca()).hasSize(1);
    }
}