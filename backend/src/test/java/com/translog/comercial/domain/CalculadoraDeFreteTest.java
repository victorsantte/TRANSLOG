package com.translog.comercial.domain;

import static com.translog.comercial.domain.FixturesComercial.HOJE;
import static com.translog.comercial.domain.FixturesComercial.bd;
import static com.translog.comercial.domain.FixturesComercial.regra;
import static com.translog.comercial.domain.FixturesComercial.regraFixa;
import static com.translog.comercial.domain.FixturesComercial.tabela;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.testes.Reflexao;

class CalculadoraDeFreteTest {

    private static EntradaFrete entrada(String origem, String destino, String peso) {
        return new EntradaFrete(origem, destino, bd(peso), bd("100"), bd("10000"), HOJE);
    }

    @Test
    void calculaFixoComAdValorem() {
        TabelaFrete t = tabela(HOJE.minusDays(30), null, true,
                regra(TipoCalculo.FIXO, "SP", "RJ", "0", "1000", "800", "0", "0", "1"));
        ResultadoFrete r = CalculadoraDeFrete.calcular(List.of(t), entrada("sp", "rj", "300"));
        assertThat(r.tipoCalculo()).isEqualTo(TipoCalculo.FIXO);
        assertThat(r.valorFrete()).isEqualByComparingTo("800.00");
        assertThat(r.adValorem()).isEqualByComparingTo("100.00");
        assertThat(r.total()).isEqualByComparingTo("900.00");
    }

    @Test
    void calculaPorKmPorKgEMisto() {
        TabelaFrete t = tabela(HOJE.minusDays(30), null, true,
                regra(TipoCalculo.POR_KM, "SP", "RJ", "0", "100", "0", "3", "0", "0"),
                regra(TipoCalculo.POR_KG, "SP", "RJ", "100.01", "500", "0", "0", "0.2", "0"),
                regra(TipoCalculo.MISTO, "SP", "RJ", "500.01", "5000", "50", "1", "0.1", "0.5"));
        assertThat(CalculadoraDeFrete.calcular(List.of(t), entrada("SP", "RJ", "100")).total())
                .isEqualByComparingTo("300.00");
        assertThat(CalculadoraDeFrete.calcular(List.of(t), entrada("SP", "RJ", "300")).total())
                .isEqualByComparingTo("60.00");
        ResultadoFrete misto = CalculadoraDeFrete.calcular(List.of(t), entrada("SP", "RJ", "1000"));
        assertThat(misto.valorFrete()).isEqualByComparingTo("250.00");
        assertThat(misto.adValorem()).isEqualByComparingTo("50.00");
        assertThat(misto.total()).isEqualByComparingTo("300.00");
    }

    @Test
    void valorDeMercadoriaAusenteContaComoZero() {
        TabelaFrete t = tabela(HOJE.minusDays(1), null, true,
                regra(TipoCalculo.FIXO, "SP", "RJ", "0", "10", "100", "0", "0", "5"));
        EntradaFrete sem = new EntradaFrete("SP", "RJ", bd("5"), bd("1"), null, HOJE);
        assertThat(CalculadoraDeFrete.calcular(List.of(t), sem).total()).isEqualByComparingTo("100.00");
    }

    @Test
    void ignoraTabelasInativasEForaDaVigencia() {
        TabelaFrete inativa = tabela(HOJE.minusDays(30), null, false, regraFixa("SP", "RJ", "0", "1000", "1"));
        TabelaFrete futura = tabela(HOJE.plusDays(1), null, true, regraFixa("SP", "RJ", "0", "1000", "2"));
        TabelaFrete vencida = tabela(HOJE.minusDays(30), HOJE.minusDays(1), true, regraFixa("SP", "RJ", "0", "1000", "3"));
        TabelaFrete vigente = tabela(HOJE.minusDays(30), HOJE, true, regraFixa("SP", "RJ", "0", "1000", "4"));
        ResultadoFrete r = CalculadoraDeFrete.calcular(List.of(inativa, futura, vencida, vigente),
                entrada("SP", "RJ", "10"));
        assertThat(r.total()).isEqualByComparingTo("4.00");
    }

    @Test
    void entreTabelasVigentesPrefereAIniciadaMaisRecentemente() {
        TabelaFrete antiga = tabela(HOJE.minusDays(90), null, true, regraFixa("SP", "RJ", "0", "1000", "10"));
        TabelaFrete recente = tabela(HOJE.minusDays(10), null, true, regraFixa("SP", "RJ", "0", "1000", "20"));
        assertThat(CalculadoraDeFrete.calcular(List.of(antiga, recente), entrada("SP", "RJ", "10")).total())
                .isEqualByComparingTo("20.00");
    }

    @Test
    void usaAPrimeiraRegraQueCasaDentroDaTabela() {
        TabelaFrete t = tabela(HOJE.minusDays(10), null, true, regraFixa("SP", "MG", "0", "1000", "10"),
                regraFixa("SP", "RJ", "0", "1000", "20"), regraFixa("SP", "RJ", "0", "1000", "30"));
        assertThat(CalculadoraDeFrete.calcular(List.of(t), entrada("SP", "RJ", "10")).total())
                .isEqualByComparingTo("20.00");
    }

    @Test
    void semRegraAplicavelLancaErro() {
        TabelaFrete t = tabela(HOJE.minusDays(10), null, true, regraFixa("SP", "RJ", "0", "100", "10"));
        assertThatThrownBy(() -> CalculadoraDeFrete.calcular(List.of(t), entrada("SP", "RJ", "101")))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("SP -> RJ");
        assertThatThrownBy(() -> CalculadoraDeFrete.calcular(List.of(), entrada("SP", "RJ", "10")))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void resultadoCarregaOIdDaRegra() {
        TabelaFrete t = tabela(HOJE.minusDays(10), null, true, regraFixa("SP", "RJ", "0", "100", "10"));
        Reflexao.definir(t.getRegras().get(0), "id", 77L);
        assertThat(CalculadoraDeFrete.calcular(List.of(t), entrada("SP", "RJ", "10")).idRegra()).isEqualTo(77L);
        BigDecimal arredondado = CalculadoraDeFrete.calcular(List.of(t), entrada("SP", "RJ", "10")).total();
        assertThat(arredondado.scale()).isEqualTo(2);
    }
}
