package com.translog.rastreabilidade.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.testes.Reflexao;

class PosicaoViagemTest {

    private static final UUID VIAGEM = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MOTORISTA = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant CAPTURADO_EM = Instant.parse("2026-06-15T12:00:00Z");
    private static final Instant RECEBIDO_EM = Instant.parse("2026-06-15T12:00:07Z");

    private static PosicaoViagem posicao(double latitude, double longitude) {
        return new PosicaoViagem(VIAGEM, MOTORISTA, latitude, longitude, CAPTURADO_EM, RECEBIDO_EM);
    }

    @Test
    void posicaoGuardaOsDados() {
        PosicaoViagem p = posicao(-23.55, -46.63);

        assertThat(p.getId()).isNull();
        assertThat(p.getIdViagem()).isEqualTo(VIAGEM);
        assertThat(p.getIdMotorista()).isEqualTo(MOTORISTA);
        assertThat(p.getLatitude()).isEqualTo(-23.55);
        assertThat(p.getLongitude()).isEqualTo(-46.63);
        assertThat(p.getCapturadoEm()).isEqualTo(CAPTURADO_EM);
        assertThat(p.getRecebidoEm()).isEqualTo(RECEBIDO_EM);

        Reflexao.definir(p, "id", "65f0c0ffee00000000000001");
        assertThat(p.getId()).isEqualTo("65f0c0ffee00000000000001");
        Reflexao.invocarGetters(p);
        assertThat(Reflexao.instanciarVazio(PosicaoViagem.class)).isInstanceOf(PosicaoViagem.class);
    }

    @Test
    void coordenadasNoLimiteSaoAceitasEForaDeleNao() {
        assertThat(posicao(90, 180).getLatitude()).isEqualTo(90);
        assertThat(posicao(-90, -180).getLongitude()).isEqualTo(-180);
        assertThat(posicao(0, 0).getLatitude()).isZero();

        assertThatThrownBy(() -> posicao(90.1, 0)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Latitude fora do intervalo permitido");
        assertThatThrownBy(() -> posicao(-90.1, 0)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Latitude fora do intervalo permitido");
        assertThatThrownBy(() -> posicao(0, 180.1)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Longitude fora do intervalo permitido");
        assertThatThrownBy(() -> posicao(0, -180.1)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Longitude fora do intervalo permitido");
    }

    @Test
    void coordenadaNaoNumericaNaoPassaPelaFaixa() {
        assertThatThrownBy(() -> posicao(Double.NaN, 0)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Latitude fora do intervalo permitido");
        assertThatThrownBy(() -> posicao(Double.POSITIVE_INFINITY, 0)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Latitude fora do intervalo permitido");
        assertThatThrownBy(() -> posicao(0, Double.NaN)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Longitude fora do intervalo permitido");
        assertThatThrownBy(() -> posicao(0, Double.NEGATIVE_INFINITY)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Longitude fora do intervalo permitido");
    }

    @Test
    void validacaoDeCoordenadaEUtilizavelIsolada() {
        assertThat(PosicaoViagem.latitudeValida(-23.55)).isEqualTo(-23.55);
        assertThat(PosicaoViagem.longitudeValida(-46.63)).isEqualTo(-46.63);
        assertThatThrownBy(() -> PosicaoViagem.latitudeValida(90.5))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> PosicaoViagem.longitudeValida(180.5))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void posicaoExigeOsCamposObrigatorios() {
        assertThatThrownBy(() -> new PosicaoViagem(null, MOTORISTA, 0, 0, CAPTURADO_EM, RECEBIDO_EM))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("Viagem");
        assertThatThrownBy(() -> new PosicaoViagem(VIAGEM, null, 0, 0, CAPTURADO_EM, RECEBIDO_EM))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("Motorista");
        assertThatThrownBy(() -> new PosicaoViagem(VIAGEM, MOTORISTA, 0, 0, null, RECEBIDO_EM))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("captura");
        assertThatThrownBy(() -> new PosicaoViagem(VIAGEM, MOTORISTA, 0, 0, CAPTURADO_EM, null))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("recebimento");
    }
}
