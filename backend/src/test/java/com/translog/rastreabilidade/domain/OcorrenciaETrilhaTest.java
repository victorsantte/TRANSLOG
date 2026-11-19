package com.translog.rastreabilidade.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.Arquivo;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.testes.Reflexao;

class OcorrenciaETrilhaTest {

    private static final Instant AGORA = Instant.parse("2026-06-15T12:00:00Z");

    private static Ocorrencia ocorrencia(TipoOcorrencia tipo, String lat, String lon) {
        return new Ocorrencia(tipo, " Entregue ao porteiro ", new BigDecimal(lat), new BigDecimal(lon), 1L, 2L, 3L,
                4L, AGORA);
    }

    private static Arquivo arquivo() {
        return new Arquivo("chave", "foto.png", "image/png", 10, "sha", 4L);
    }

    @Test
    void ocorrenciaGuardaOsDadosEOsComprovantes() {
        Ocorrencia o = ocorrencia(TipoOcorrencia.ENTREGUE, "-23.5", "-46.6");

        ComprovanteEntrega c = o.anexar(TipoComprovante.FOTO, arquivo(), " Maria ", "123", AGORA);

        assertThat(o.getDescricao()).isEqualTo("Entregue ao porteiro");
        assertThat(o.getTipo()).isEqualTo(TipoOcorrencia.ENTREGUE);
        assertThat(o.getComprovantes()).containsExactly(c);
        assertThat(c.getNomeRecebedor()).isEqualTo("Maria");
        assertThat(c.getOcorrencia()).isSameAs(o);
        assertThat(o.snapshot()).containsEntry("tipo", "ENTREGUE").containsEntry("comprovantes", 1);
        Reflexao.invocarGetters(o);
        Reflexao.invocarGetters(c);
        assertThat(Reflexao.instanciarVazio(Ocorrencia.class)).isInstanceOf(Ocorrencia.class);
        assertThat(Reflexao.instanciarVazio(ComprovanteEntrega.class)).isInstanceOf(ComprovanteEntrega.class);
    }

    @Test
    void coordenadasNoLimiteSaoAceitasEForaDeleNao() {
        assertThat(ocorrencia(TipoOcorrencia.ATRASO, "90", "180").getLatitude()).isEqualByComparingTo("90");
        assertThat(ocorrencia(TipoOcorrencia.ATRASO, "-90", "-180").getLongitude()).isEqualByComparingTo("-180");

        assertThatThrownBy(() -> ocorrencia(TipoOcorrencia.ATRASO, "90.1", "0"))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("Latitude");
        assertThatThrownBy(() -> ocorrencia(TipoOcorrencia.ATRASO, "0", "-180.1"))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("Longitude");
    }

    @Test
    void ocorrenciaExigeOsCamposObrigatorios() {
        BigDecimal zero = BigDecimal.ZERO;
        assertThatThrownBy(() -> new Ocorrencia(null, "d", zero, zero, 1L, 2L, 3L, 4L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new Ocorrencia(TipoOcorrencia.ATRASO, " ", zero, zero, 1L, 2L, 3L, 4L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new Ocorrencia(TipoOcorrencia.ATRASO, "d", null, zero, 1L, 2L, 3L, 4L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new Ocorrencia(TipoOcorrencia.ATRASO, "d", zero, zero, null, 2L, 3L, 4L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new Ocorrencia(TipoOcorrencia.ATRASO, "d", zero, zero, 1L, null, 3L, 4L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new Ocorrencia(TipoOcorrencia.ATRASO, "d", zero, zero, 1L, 2L, null, 4L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new Ocorrencia(TipoOcorrencia.ATRASO, "d", zero, zero, 1L, 2L, 3L, null, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void comprovanteExigeTipoArquivoERecebedorDentroDosLimites() {
        Ocorrencia o = ocorrencia(TipoOcorrencia.ENTREGUE, "0", "0");

        assertThatThrownBy(() -> o.anexar(null, arquivo(), "Maria", "123", AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> o.anexar(TipoComprovante.FOTO, null, "Maria", "123", AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> o.anexar(TipoComprovante.FOTO, arquivo(), " ", "123", AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> o.anexar(TipoComprovante.FOTO, arquivo(), "Maria", null, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> o.anexar(TipoComprovante.FOTO, arquivo(), "M".repeat(101), "123", AGORA))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("100");
        assertThatThrownBy(() -> o.anexar(TipoComprovante.FOTO, arquivo(), "Maria", "1".repeat(21), AGORA))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("20");
        assertThat(o.getComprovantes()).isEmpty();

        o.anexar(TipoComprovante.DOCUMENTO, arquivo(), "M".repeat(100), "1".repeat(20), AGORA);
        assertThat(o.getComprovantes()).hasSize(1);
    }

    @Test
    void eventoDeMudancaDeStatusDescreveAAlteracao() {
        EventoRastreamento e = EventoRastreamento.mudancaDeStatus("CONSOLIDADO", "EM_ROTA", 1L, 2L, 3L, AGORA);

        assertThat(e.getTipoEvento()).isEqualTo(TipoEvento.MUDANCA_STATUS);
        assertThat(e.getStatusAnterior()).isEqualTo("CONSOLIDADO");
        assertThat(e.getStatusNovo()).isEqualTo("EM_ROTA");
        assertThat(e.getDescricao()).isEqualTo("Status alterado de CONSOLIDADO para EM_ROTA");
        assertThat(e.getIdViagem()).isEqualTo(2L);
        assertThat(e.getOrigem()).isEqualTo("WEB");
        Reflexao.invocarGetters(e);
        assertThat(Reflexao.instanciarVazio(EventoRastreamento.class)).isInstanceOf(EventoRastreamento.class);
    }

    @Test
    void eventoDeRegistroDoPedidoParteDoStatusInicial() {
        EventoRastreamento e = EventoRastreamento.mudancaDeStatus(null, "AGUARDANDO_CONSOLIDACAO", 1L, null, 3L,
                AGORA);

        assertThat(e.getStatusAnterior()).isEqualTo(EventoRastreamento.STATUS_INICIAL);
        assertThat(e.getDescricao()).isEqualTo("Pedido registrado como AGUARDANDO_CONSOLIDACAO");
        assertThat(e.getIdViagem()).isNull();
    }

    @Test
    void eventoExigeStatusNovoPedidoEUsuario() {
        assertThatThrownBy(() -> EventoRastreamento.mudancaDeStatus("A", " ", 1L, null, 3L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> EventoRastreamento.mudancaDeStatus(" ", "B", 1L, null, 3L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> EventoRastreamento.mudancaDeStatus("A", "B", null, null, 3L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> EventoRastreamento.mudancaDeStatus("A", "B", 1L, null, null, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
    }
}
