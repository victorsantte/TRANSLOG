package com.translog.viagens.domain;

import static com.translog.viagens.domain.FixturesViagens.CAPACIDADE;
import static com.translog.viagens.domain.FixturesViagens.LOCAL_CD;
import static com.translog.viagens.domain.FixturesViagens.LOCAL_P;
import static com.translog.viagens.domain.FixturesViagens.LOCAL_Q;
import static com.translog.viagens.domain.FixturesViagens.LOCAL_R;
import static com.translog.viagens.domain.FixturesViagens.SAIDA;
import static com.translog.viagens.domain.FixturesViagens.carga;
import static com.translog.viagens.domain.FixturesViagens.seca;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.Aptidao;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.TipoCarga;
import com.translog.viagens.domain.CapacidadeDaViagem.Utilizacao;
import com.translog.viagens.domain.FechamentoDeViagem.CargaParaFechamento;
import com.translog.viagens.domain.GeradorDeRoteiro.PontoDoRoteiro;
import com.translog.viagens.domain.GeradorDeRoteiro.Roteiro;

class RegrasDeViagemTest {

    @Test
    void capacidadeExatamenteNoLimiteEPermitida() {
        Utilizacao uso = CapacidadeDaViagem.verificar(
                List.of(seca(1, "600", "4", LOCAL_P), seca(2, "400", "6", LOCAL_Q)), CAPACIDADE);

        assertThat(uso.pesoKg()).isEqualByComparingTo("1000");
        assertThat(uso.volumeM3()).isEqualByComparingTo("10");
        assertThat(uso.percentual()).isEqualByComparingTo("100.00");
    }

    @Test
    void umQuiloAcimaDaCapacidadeERecusado() {
        assertThatThrownBy(() -> CapacidadeDaViagem.verificar(
                List.of(seca(1, "600", "4", LOCAL_P), seca(2, "401", "6", LOCAL_Q)), CAPACIDADE))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("RN-04").hasMessageContaining("peso total 1001")
                .hasMessageNotContaining("volume");
    }

    @Test
    void volumeAcimaDaCapacidadeERecusadoEPesoEVolumeJuntosListamOsDois() {
        assertThatThrownBy(() -> CapacidadeDaViagem.verificar(List.of(seca(1, "10", "10.001", LOCAL_P)), CAPACIDADE))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("volume total 10.001").hasMessageNotContaining("peso");
        assertThatThrownBy(() -> CapacidadeDaViagem.verificar(List.of(seca(1, "1001", "11", LOCAL_P)), CAPACIDADE))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("peso total").hasMessageContaining("volume total");
    }

    @Test
    void percentualUsaOMaiorEntrePesoEVolume() {
        assertThat(CapacidadeDaViagem.percentual(new BigDecimal("250"), new BigDecimal("5"), CAPACIDADE))
                .isEqualByComparingTo("50.00");
        assertThat(CapacidadeDaViagem.percentual(new BigDecimal("750"), new BigDecimal("2"), CAPACIDADE))
                .isEqualByComparingTo("75.00");
        assertThat(CapacidadeDaViagem.percentual(BigDecimal.ZERO, BigDecimal.ZERO, CAPACIDADE))
                .isEqualByComparingTo("0.00");
    }

    @Test
    void semCargasNaoHaUtilizacao() {
        Utilizacao uso = CapacidadeDaViagem.verificar(List.of(), CAPACIDADE);

        assertThat(uso.percentual()).isEqualByComparingTo("0");
    }

    @Test
    void perigosaSoViajaComPerigosas() {
        CargaDoPedido perigosa = carga(1, TipoCarga.PERIGOSA, "1", "1", LOCAL_CD, LOCAL_P);
        CargaDoPedido outraPerigosa = carga(2, TipoCarga.PERIGOSA, "1", "1", LOCAL_CD, LOCAL_Q);
        CargaDoPedido seca = seca(3, "1", "1", LOCAL_R);
        CargaDoPedido refrigerada = carga(4, TipoCarga.REFRIGERADA, "1", "1", LOCAL_CD, LOCAL_R);

        assertThatCode(() -> CompatibilidadeDeCargas.verificar(List.of(perigosa, outraPerigosa)))
                .doesNotThrowAnyException();
        assertThatCode(() -> CompatibilidadeDeCargas.verificar(List.of(seca, refrigerada)))
                .doesNotThrowAnyException();
        assertThatCode(() -> CompatibilidadeDeCargas.verificar(List.of())).doesNotThrowAnyException();
        assertThatThrownBy(() -> CompatibilidadeDeCargas.verificar(List.of(perigosa, seca)))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("RN-06")
                .hasMessageContaining("PT-1 (PERIGOSA)").hasMessageContaining("PT-3 (SECA)");
        assertThatThrownBy(() -> CompatibilidadeDeCargas.verificar(List.of(refrigerada, perigosa)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void veiculoEMotoristaAptosPassam() {
        assertThatCode(() -> RegrasDeInicio.exigirAmbosAptos(Aptidao.de(List.of()), Aptidao.de(List.of())))
                .doesNotThrowAnyException();
    }

    @Test
    void inaptidaoDevolveTodosOsMotivosDosDois() {
        Aptidao veiculoInapto = Aptidao.de(List.of("CRLV vencido", "seguro vencido"));
        Aptidao motoristaInapto = Aptidao.de(List.of("CNH vencida"));
        Aptidao apto = Aptidao.de(List.of());

        assertThatThrownBy(() -> RegrasDeInicio.exigirAmbosAptos(veiculoInapto, motoristaInapto))
                .hasMessageContaining("Veículo inapto: CRLV vencido; seguro vencido")
                .hasMessageContaining("Motorista inapto: CNH vencida");
        assertThatThrownBy(() -> RegrasDeInicio.exigirAmbosAptos(veiculoInapto, apto))
                .hasMessageContaining("Veículo inapto").hasMessageNotContaining("Motorista");
        assertThatThrownBy(() -> RegrasDeInicio.exigirAmbosAptos(apto, motoristaInapto))
                .hasMessageContaining("Motorista inapto").hasMessageNotContaining("Veículo");
    }

    @Test
    void documentosFiscaisPendentesImpedemOInicio() {
        assertThatCode(() -> RegrasDeInicio.exigirDocumentosFiscais(List.of())).doesNotThrowAnyException();
        assertThatThrownBy(() -> RegrasDeInicio.exigirDocumentosFiscais(List.of("CT-e ausente", "MDF-e ausente")))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("RN-14")
                .hasMessageContaining("CT-e ausente; MDF-e ausente");
    }

    @Test
    void fechamentoExigeOcorrenciaFinalEmTodasAsCargas() {
        assertThatCode(() -> FechamentoDeViagem.exigirFechavel(List.of(
                new CargaParaFechamento(1L, "PT-1", ResultadoFinal.ENTREGUE, false),
                new CargaParaFechamento(2L, "PT-2", ResultadoFinal.DEVOLVIDO, false),
                new CargaParaFechamento(3L, "PT-3", ResultadoFinal.AVARIADO, false)))).doesNotThrowAnyException();
        assertThatCode(() -> FechamentoDeViagem.exigirFechavel(List.of())).doesNotThrowAnyException();
        assertThatThrownBy(() -> FechamentoDeViagem.exigirFechavel(List.of(
                new CargaParaFechamento(1L, "PT-1", ResultadoFinal.ENTREGUE, false),
                new CargaParaFechamento(2L, "PT-2", null, false))))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("RN-05")
                .hasMessageContaining("pedido PT-2 sem ocorrência final").hasMessageNotContaining("PT-1");
    }

    @Test
    void avariaPendenteImpedeOFechamentoMesmoComOcorrenciaFinal() {
        assertThatThrownBy(() -> FechamentoDeViagem.exigirFechavel(List.of(
                new CargaParaFechamento(1L, "PT-1", ResultadoFinal.AVARIADO, true))))
                .hasMessageContaining("RN-08").hasMessageContaining("pedido PT-1 com avaria pendente");
        assertThatThrownBy(() -> FechamentoDeViagem.exigirFechavel(List.of(
                new CargaParaFechamento(1L, "PT-1", null, true))))
                .hasMessageContaining("sem ocorrência final").hasMessageContaining("avaria pendente");
    }

    @Test
    void roteiroVaiDasColetasParaAsEntregasPeloVizinhoMaisProximo() {
        CargaDoPedido a = seca(1, "10", "1", LOCAL_R);
        CargaDoPedido b = seca(2, "10", "1", LOCAL_P);
        CargaDoPedido c = carga(3, TipoCarga.SECA, "10", "1", LOCAL_Q, LOCAL_P);

        Roteiro roteiro = GeradorDeRoteiro.sugerir(LOCAL_CD, List.of(a, b, c), SAIDA);

        assertThat(roteiro.paradas()).extracting(p -> p.tipo() + ":" + p.local().idEndereco())
                .containsExactly("COLETA:3", "ENTREGA:2", "ENTREGA:4");
        assertThat(roteiro.paradas()).extracting(GeradorDeRoteiro.ParadaDoRoteiro::sequencia)
                .containsExactly(1, 2, 3);
        double esperado = LOCAL_CD.distanciaKm(LOCAL_Q) + LOCAL_Q.distanciaKm(LOCAL_P)
                + LOCAL_P.distanciaKm(LOCAL_R);
        assertThat(roteiro.distanciaKm()).isEqualByComparingTo(BigDecimal.valueOf(esperado).setScale(2,
                java.math.RoundingMode.HALF_UP));
        assertThat(roteiro.paradas().get(0).chegadaPrevista()).isAfter(SAIDA);
        assertThat(roteiro.paradas().get(2).chegadaPrevista()).isAfter(roteiro.paradas().get(1).chegadaPrevista());
    }

    @Test
    void roteiroEscolheOMaisPertoMesmoQuandoNaoEOPrimeiroDaLista() {
        Roteiro roteiro = GeradorDeRoteiro.sugerir(LOCAL_CD,
                List.of(seca(1, "1", "1", LOCAL_R), seca(2, "1", "1", LOCAL_P)), SAIDA);

        assertThat(roteiro.paradas()).extracting(p -> p.local().idEndereco()).containsExactly(2L, 4L);
    }

    @Test
    void roteiroSemCargasENuloEmDistancia() {
        Roteiro roteiro = GeradorDeRoteiro.sugerir(LOCAL_CD, List.of(), SAIDA);

        assertThat(roteiro.paradas()).isEmpty();
        assertThat(roteiro.distanciaKm()).isEqualByComparingTo("0");
    }

    @Test
    void ordemManualRecalculaDistanciaEHorarios() {
        List<PontoDoRoteiro> longa = List.of(new PontoDoRoteiro(TipoParada.ENTREGA, LOCAL_R),
                new PontoDoRoteiro(TipoParada.ENTREGA, LOCAL_P));

        Roteiro manual = GeradorDeRoteiro.cronometrar(LOCAL_CD, longa, SAIDA);
        Roteiro sugerido = GeradorDeRoteiro.sugerir(LOCAL_CD,
                List.of(seca(1, "1", "1", LOCAL_R), seca(2, "1", "1", LOCAL_P)), SAIDA);

        assertThat(manual.distanciaKm()).isGreaterThan(sugerido.distanciaKm());
        assertThat(manual.paradas().get(0).local()).isEqualTo(LOCAL_R);
    }
}
