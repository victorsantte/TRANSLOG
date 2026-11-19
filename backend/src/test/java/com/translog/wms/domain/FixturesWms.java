package com.translog.wms.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.translog.comum.domain.TipoCarga;
import com.translog.testes.Reflexao;
import com.translog.wms.domain.Endereco.DadosEndereco;
import com.translog.wms.domain.ItemCarga.DadosItem;
import com.translog.wms.domain.Parte.DadosParte;
import com.translog.wms.domain.PedidoTransporte.DadosPedido;
import com.translog.wms.domain.PosicaoEstoque.DadosPosicao;

final class FixturesWms {

    static final Instant AGORA = Instant.parse("2026-06-15T12:00:00Z");
    static final Instant JANELA_INICIO = Instant.parse("2026-06-16T08:00:00Z");
    static final Instant JANELA_FIM = Instant.parse("2026-06-16T18:00:00Z");

    static DadosEndereco dadosEndereco() {
        return new DadosEndereco("Rua A", "10", null, "Centro", "São Paulo", "SP", "01001000",
                new BigDecimal("-23.55"), new BigDecimal("-46.63"), "3550308");
    }

    static Endereco endereco(Long id) {
        Endereco e = new Endereco(dadosEndereco());
        Reflexao.definir(e, "id", id);
        return e;
    }

    static DadosParte dadosParte() {
        return new DadosParte("J", "12.ABC.345/0001-00", "Empresa", null, null, null, dadosEndereco());
    }

    static Parte parte() {
        return new Parte(dadosParte(), endereco(1L));
    }

    static DadosItem item(String peso, String volume) {
        return new DadosItem("Caixa", 2, new BigDecimal(peso), new BigDecimal(volume), BigDecimal.TEN);
    }

    static DadosPedido dadosPedido(Tomador tomador, DadosItem... itens) {
        return new DadosPedido(TipoCarga.SECA, JANELA_INICIO, JANELA_FIM, tomador, List.of(itens));
    }

    static PedidoTransporte pedido() {
        return pedido(100L, 1L);
    }

    static PedidoTransporte pedido(Long id, Long idCd) {
        PedidoTransporte p = new PedidoTransporte("PT-1", 5L, idCd, 7L,
                dadosPedido(Tomador.REMETENTE, item("100", "1"), item("50", "0.5")), endereco(1L), endereco(2L),
                parte(), parte(), null, AGORA);
        Reflexao.definir(p, "id", id);
        return p;
    }

    static PedidoTransporte pedidoEm(StatusPedido status) {
        PedidoTransporte p = pedido();
        Reflexao.definir(p, "status", status);
        return p;
    }

    static CentroDistribuicao centro(Long id) {
        CentroDistribuicao c = new CentroDistribuicao("CD Sul", endereco(3L), 9L);
        Reflexao.definir(c, "id", id);
        return c;
    }

    static Doca doca(CentroDistribuicao centro) {
        return new Doca(centro, "D1", TipoDoca.MISTA);
    }

    static PosicaoEstoque posicao(CentroDistribuicao centro, String codigo, String capacidade) {
        PosicaoEstoque p = new PosicaoEstoque(centro,
                new DadosPosicao(codigo, "A", "P1", 1, new BigDecimal(capacidade)));
        Reflexao.definir(p, "id", (long) codigo.hashCode());
        return p;
    }

    private FixturesWms() {
    }
}
