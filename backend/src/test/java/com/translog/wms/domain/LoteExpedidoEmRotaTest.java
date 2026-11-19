package com.translog.wms.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;

class LoteExpedidoEmRotaTest {

    @Test
    void pedidoEmRotaGanhaLoteExpedidoSemPosicao() {
        PedidoTransporte pedido = FixturesWms.pedidoEm(StatusPedido.EM_ROTA);

        LoteCarga lote = LoteCarga.expedidoEmRota("LT-20260615-ABC123", pedido, FixturesWms.AGORA);

        assertThat(lote.getStatus()).isEqualTo(StatusLote.EXPEDIDO);
        assertThat(lote.getPedido()).isSameAs(pedido);
        assertThat(lote.getCodigoLote()).isEqualTo("LT-20260615-ABC123");
        assertThat(lote.getDataRecebimento()).isEqualTo(FixturesWms.AGORA);
    }

    @Test
    void pedidoForaDeRotaNaoGanhaLote() {
        PedidoTransporte pedido = FixturesWms.pedidoEm(StatusPedido.CONSOLIDADO);

        assertThatThrownBy(() -> LoteCarga.expedidoEmRota("LT-1", pedido, FixturesWms.AGORA))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("não está em rota");
    }

    @Test
    void codigoDoLoteEObrigatorio() {
        PedidoTransporte pedido = FixturesWms.pedidoEm(StatusPedido.EM_ROTA);

        assertThatThrownBy(() -> LoteCarga.expedidoEmRota(" ", pedido, FixturesWms.AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
    }
}
