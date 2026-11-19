package com.translog.comum.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class LocalizacaoEValidacoesTest {

    @Test
    void distanciaEntrePontosUsaHaversine() {
        Localizacao saoPaulo = new Localizacao(1L, -23.5505, -46.6333);
        Localizacao rio = new Localizacao(2L, -22.9068, -43.1729);

        assertThat(saoPaulo.distanciaKm(rio)).isCloseTo(360.0, within(5.0));
        assertThat(saoPaulo.distanciaKm(saoPaulo)).isZero();
        assertThat(rio.distanciaKm(saoPaulo)).isEqualTo(saoPaulo.distanciaKm(rio));
        assertThat(new Localizacao(1L, 0, 0).distanciaKm(new Localizacao(2L, 0, 1))).isCloseTo(111.19, within(0.1));
    }

    @Test
    void tipoDeCargaTemOsTresValoresDoDominio() {
        assertThat(TipoCarga.values()).containsExactly(TipoCarga.SECA, TipoCarga.REFRIGERADA, TipoCarga.PERIGOSA);
        assertThat(TipoCarga.valueOf("PERIGOSA")).isEqualTo(TipoCarga.PERIGOSA);
    }

    @Test
    void obrigatorioRecusaNulo() {
        assertThat(Validacoes.obrigatorio("x", "Campo")).isEqualTo("x");
        assertThatThrownBy(() -> Validacoes.obrigatorio(null, "Campo")).hasMessage("Campo é obrigatório");
    }

    @Test
    void textoAparaERecusaVazio() {
        assertThat(Validacoes.texto("  a ", "Campo")).isEqualTo("a");
        assertThatThrownBy(() -> Validacoes.texto(null, "Campo")).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> Validacoes.texto("  ", "Campo")).isInstanceOf(RegraDeNegocioException.class);
        assertThat(Validacoes.textoOuVazio(null)).isEmpty();
        assertThat(Validacoes.textoOuVazio(" a ")).isEqualTo("a");
    }

    @Test
    void padraoExigeCorrespondencia() {
        assertThat(Validacoes.padrao("12", "[0-9]{2}", "ruim")).isEqualTo("12");
        assertThatThrownBy(() -> Validacoes.padrao("1", "[0-9]{2}", "ruim")).hasMessage("ruim");
        assertThatThrownBy(() -> Validacoes.padrao(null, "[0-9]{2}", "ruim")).hasMessage("ruim");
    }

    @Test
    void numerosPositivosENaoNegativos() {
        assertThat(Validacoes.positivo(BigDecimal.ONE, "N")).isEqualByComparingTo("1");
        assertThatThrownBy(() -> Validacoes.positivo(BigDecimal.ZERO, "N")).hasMessageContaining("maior que zero");
        assertThatThrownBy(() -> Validacoes.positivo(null, "N")).isInstanceOf(RegraDeNegocioException.class);
        assertThat(Validacoes.naoNegativo(BigDecimal.ZERO, "N")).isEqualByComparingTo("0");
        assertThatThrownBy(() -> Validacoes.naoNegativo(new BigDecimal("-1"), "N"))
                .hasMessageContaining("negativo");
        assertThatThrownBy(() -> Validacoes.naoNegativo(null, "N")).isInstanceOf(RegraDeNegocioException.class);
        assertThat(Validacoes.inteiroPositivo(1, "N")).isEqualTo(1);
        assertThatThrownBy(() -> Validacoes.inteiroPositivo(0, "N")).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> Validacoes.inteiroPositivo(null, "N")).isInstanceOf(RegraDeNegocioException.class);
    }
}
