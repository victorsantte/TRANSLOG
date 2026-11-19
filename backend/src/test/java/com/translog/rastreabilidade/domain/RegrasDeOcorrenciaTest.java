package com.translog.rastreabilidade.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.Localizacao;
import com.translog.comum.domain.RegraDeNegocioException;

class RegrasDeOcorrenciaTest {

    private static final Instant AGORA = Instant.parse("2026-06-15T12:00:00Z");
    private static final Localizacao DESTINO = new Localizacao(9L, -23.55, -46.63);

    private static Ocorrencia ocorrencia(TipoOcorrencia tipo, Long pedido, Long viagem) {
        return new Ocorrencia(tipo, "Descrição", new BigDecimal("-23.5"), new BigDecimal("-46.6"), pedido, viagem,
                3L, 4L, AGORA);
    }

    @Test
    void ocorrenciaSoComPedidoEViagemEmRota() {
        RegrasDeOcorrencia.exigirEmRota("EM_ROTA", "PT-1", "EM_ROTA");

        assertThatThrownBy(() -> RegrasDeOcorrencia.exigirEmRota("EM_ROTA", "PT-1", "PLANEJADA"))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("viagem em rota");
        assertThatThrownBy(() -> RegrasDeOcorrencia.exigirEmRota("ENTREGUE", "PT-1", "EM_ROTA"))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("pedido em rota");
    }

    @Test
    void coordenadasInformadasSaoMantidas() {
        var c = RegrasDeOcorrencia.coordenadas(new BigDecimal("-1.5"), new BigDecimal("2.5"), DESTINO);

        assertThat(c.latitude()).isEqualByComparingTo("-1.5");
        assertThat(c.longitude()).isEqualByComparingTo("2.5");
    }

    @Test
    void semCoordenadasUsaODestinoDoPedido() {
        var c = RegrasDeOcorrencia.coordenadas(null, null, DESTINO);

        assertThat(c.latitude()).isEqualByComparingTo("-23.55");
        assertThat(c.longitude()).isEqualByComparingTo("-46.63");
    }

    @Test
    void latitudeELongitudeVemJuntas() {
        assertThatThrownBy(() -> RegrasDeOcorrencia.coordenadas(BigDecimal.ONE, null, DESTINO))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> RegrasDeOcorrencia.coordenadas(null, BigDecimal.ONE, DESTINO))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void duplicadaTemMesmoTipoPedidoEViagem() {
        Ocorrencia existente = ocorrencia(TipoOcorrencia.ENTREGUE, 1L, 2L);
        List<Ocorrencia> todas = List.of(ocorrencia(TipoOcorrencia.ATRASO, 1L, 2L),
                ocorrencia(TipoOcorrencia.ENTREGUE, 9L, 2L), ocorrencia(TipoOcorrencia.ENTREGUE, 1L, 8L), existente);

        assertThat(RegrasDeOcorrencia.localizarDuplicada(todas, TipoOcorrencia.ENTREGUE, 1L, 2L))
                .containsSame(existente);
        assertThat(RegrasDeOcorrencia.localizarDuplicada(todas, TipoOcorrencia.DEVOLUCAO, 1L, 2L)).isEmpty();
        assertThat(RegrasDeOcorrencia.localizarDuplicada(List.of(), TipoOcorrencia.ENTREGUE, 1L, 2L)).isEmpty();
    }
}
