package com.translog.comercial.domain;

import static com.translog.comercial.domain.FixturesComercial.bd;
import static com.translog.comercial.domain.FixturesComercial.regra;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.testes.Reflexao;

class RegraPrecificacaoTest {

    private static RegraPrecificacao nova(TipoCalculo tipo, String base, String km, String kg, String adValorem) {
        return new RegraPrecificacao(regra(tipo, "sp", "rj", "0", "1000", base, km, kg, adValorem));
    }

    @Test
    void normalizaUfsEAceitaRegraValida() {
        RegraPrecificacao r = nova(TipoCalculo.FIXO, "500", "0", "0", "0");
        assertThat(r.getUfOrigem()).isEqualTo("SP");
        assertThat(r.getUfDestino()).isEqualTo("RJ");
        Reflexao.invocarGetters(r);
        assertThat(r.snapshot()).containsEntry("tipo_calculo", "FIXO").containsEntry("uf_origem", "SP");
    }

    @Test
    void valoresAusentesViramZero() {
        DadosRegra dados = new DadosRegra(TipoCalculo.POR_KM, "SP", "RJ", bd("0"), bd("10"), null, bd("2"), null,
                null);
        assertThat(dados.valorBase()).isEqualByComparingTo("0");
        assertThat(dados.valorPorKg()).isEqualByComparingTo("0");
        assertThat(dados.percentualAdValorem()).isEqualByComparingTo("0");
    }

    @Test
    void rejeitaUfInvalida() {
        assertThatThrownBy(() -> new RegraPrecificacao(regra(TipoCalculo.FIXO, "S1", "RJ", "0", "10", "5", "0", "0", "0")))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("UF");
        assertThatThrownBy(() -> new RegraPrecificacao(regra(TipoCalculo.FIXO, "SP", "R", "0", "10", "5", "0", "0", "0")))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void rejeitaFaixaDePesoInvalida() {
        assertThatThrownBy(() -> new RegraPrecificacao(regra(TipoCalculo.FIXO, "SP", "RJ", "-1", "10", "5", "0", "0", "0")))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("peso");
        assertThatThrownBy(() -> new RegraPrecificacao(regra(TipoCalculo.FIXO, "SP", "RJ", "10", "5", "5", "0", "0", "0")))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void rejeitaValoresNegativosEAdValoremForaDaFaixa() {
        assertThatThrownBy(() -> nova(TipoCalculo.FIXO, "-1", "0", "0", "0"))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("negativos");
        assertThatThrownBy(() -> nova(TipoCalculo.FIXO, "1", "-1", "0", "0"))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> nova(TipoCalculo.FIXO, "1", "0", "-1", "0"))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> nova(TipoCalculo.FIXO, "1", "0", "0", "-1"))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("ad valorem");
        assertThatThrownBy(() -> nova(TipoCalculo.FIXO, "1", "0", "0", "100.01"))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThat(nova(TipoCalculo.FIXO, "1", "0", "0", "100").getPercentualAdValorem()).isEqualByComparingTo("100");
    }

    @Test
    void exigeOValorUsadoPeloTipoDeCalculo() {
        assertThatThrownBy(() -> nova(TipoCalculo.FIXO, "0", "5", "5", "0"))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("FIXO");
        assertThatThrownBy(() -> nova(TipoCalculo.POR_KM, "5", "0", "5", "0"))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> nova(TipoCalculo.POR_KG, "5", "5", "0", "0"))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> nova(TipoCalculo.MISTO, "0", "0", "0", "0"))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThat(nova(TipoCalculo.MISTO, "0", "0", "1", "0")).isNotNull();
        assertThat(nova(TipoCalculo.MISTO, "0", "1", "0", "0")).isNotNull();
        assertThat(nova(TipoCalculo.MISTO, "1", "0", "0", "0")).isNotNull();
    }

    @Test
    void aplicavelConsideraUfsEFaixaComLimitesIncluidos() {
        RegraPrecificacao r = new RegraPrecificacao(regra(TipoCalculo.FIXO, "SP", "RJ", "100", "500", "10", "0", "0", "0"));
        assertThat(r.aplicavel("SP", "RJ", bd("100"))).isTrue();
        assertThat(r.aplicavel("SP", "RJ", bd("500"))).isTrue();
        assertThat(r.aplicavel("SP", "RJ", bd("99.99"))).isFalse();
        assertThat(r.aplicavel("SP", "RJ", bd("500.01"))).isFalse();
        assertThat(r.aplicavel("MG", "RJ", bd("200"))).isFalse();
        assertThat(r.aplicavel("SP", "MG", bd("200"))).isFalse();
    }

    @Test
    void calculaCadaTipoDeFrete() {
        BigDecimal km = bd("100");
        BigDecimal kg = bd("250");
        assertThat(nova(TipoCalculo.FIXO, "500", "9", "9", "0").valorDoFrete(km, kg)).isEqualByComparingTo("500.00");
        assertThat(nova(TipoCalculo.POR_KM, "9", "2.50", "9", "0").valorDoFrete(km, kg)).isEqualByComparingTo("250.00");
        assertThat(nova(TipoCalculo.POR_KG, "9", "9", "0.1234", "0").valorDoFrete(km, kg)).isEqualByComparingTo("30.85");
        assertThat(nova(TipoCalculo.MISTO, "100", "2", "0.5", "0").valorDoFrete(km, kg)).isEqualByComparingTo("425.00");
    }

    @Test
    void adValoremEPercentualSobreOValorDaMercadoria() {
        RegraPrecificacao r = nova(TipoCalculo.FIXO, "100", "0", "0", "1.5");
        assertThat(r.adValorem(bd("10000"))).isEqualByComparingTo("150.00");
        assertThat(r.adValorem(bd("333.33"))).isEqualByComparingTo("5.00");
    }
}
