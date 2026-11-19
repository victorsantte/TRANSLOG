package com.translog.financeiro.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.financeiro.domain.RetornoFiscal.DocumentoRegistrado;
import com.translog.financeiro.domain.RetornoFiscal.PedidoDaViagem;

class RetornoFiscalTest {

    private static final PedidoDaViagem P1 = new PedidoDaViagem(10L, "PED-10");
    private static final PedidoDaViagem P2 = new PedidoDaViagem(20L, "PED-20");

    @Test
    void pendenciasSemMdfeECtePorPedido() {
        List<String> pendencias = RetornoFiscal.pendenciasParaIniciar(List.of(), List.of(P1, P2));

        assertThat(pendencias).containsExactly(
                "MDF-e da viagem não registrado",
                "CT-e do pedido PED-10 não registrado",
                "CT-e do pedido PED-20 não registrado");
    }

    @Test
    void ignoraDocumentoCancelado() {
        var mdfeCancelado = new DocumentoRegistrado(TipoDocumentoFiscal.MDFE, null, false);
        var cteValido = new DocumentoRegistrado(TipoDocumentoFiscal.CTE, 10L, true);

        List<String> pendencias = RetornoFiscal.pendenciasParaIniciar(List.of(mdfeCancelado, cteValido), List.of(P1));

        assertThat(pendencias).containsExactly("MDF-e da viagem não registrado");
    }

    @Test
    void semDocumentosValidosApuraGerado() {
        var cancelado = new DocumentoRegistrado(TipoDocumentoFiscal.CTE, 10L, false);

        assertThat(RetornoFiscal.apurar(List.of(cancelado), List.of(P1))).isEqualTo(StatusEspelho.GERADO);
        assertThat(RetornoFiscal.apurar(List.of(), List.of(P1))).isEqualTo(StatusEspelho.GERADO);
    }

    @Test
    void retornoParcialQuandoFaltaCte() {
        var mdfe = new DocumentoRegistrado(TipoDocumentoFiscal.MDFE, null, true);

        assertThat(RetornoFiscal.apurar(List.of(mdfe), List.of(P1, P2))).isEqualTo(StatusEspelho.RETORNO_PARCIAL);
    }

    @Test
    void concluidoComMdfeECTesDeTodosOsPedidos() {
        var mdfe = new DocumentoRegistrado(TipoDocumentoFiscal.MDFE, null, true);
        var cte1 = new DocumentoRegistrado(TipoDocumentoFiscal.CTE, 10L, true);
        var cte2 = new DocumentoRegistrado(TipoDocumentoFiscal.CTE, 20L, true);

        assertThat(RetornoFiscal.apurar(List.of(mdfe, cte1, cte2), List.of(P1, P2)))
                .isEqualTo(StatusEspelho.CONCLUIDO);
        assertThat(RetornoFiscal.pendenciasParaIniciar(List.of(mdfe, cte1, cte2), List.of(P1, P2))).isEmpty();
    }
}