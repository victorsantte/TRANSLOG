package com.translog.viagens.domain;

import static com.translog.viagens.domain.FixturesViagens.AGORA;
import static com.translog.viagens.domain.FixturesViagens.CAPACIDADE;
import static com.translog.viagens.domain.FixturesViagens.CD;
import static com.translog.viagens.domain.FixturesViagens.LOCAL_CD;
import static com.translog.viagens.domain.FixturesViagens.LOCAL_P;
import static com.translog.viagens.domain.FixturesViagens.LOCAL_Q;
import static com.translog.viagens.domain.FixturesViagens.LOCAL_R;
import static com.translog.viagens.domain.FixturesViagens.SAIDA;
import static com.translog.viagens.domain.FixturesViagens.carga;
import static com.translog.viagens.domain.FixturesViagens.dados;
import static com.translog.viagens.domain.FixturesViagens.planejar;
import static com.translog.viagens.domain.FixturesViagens.seca;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.TipoCarga;
import com.translog.testes.Reflexao;
import com.translog.viagens.domain.Viagem.DadosViagem;

class ViagemTest {

    private static final Instant FIM = Instant.parse("2026-06-15T18:00:00Z");

    private static Viagem comIds(Viagem v) {
        long id = 100;
        for (ParadaViagem p : v.getParadas()) {
            Reflexao.definir(p, "id", id++);
        }
        return v;
    }

    private static Viagem duasCargas() {
        return comIds(planejar(seca(1, "300", "2", LOCAL_R), seca(2, "200", "5", LOCAL_P)));
    }

    private static List<CargaDoPedido> cargasDuas() {
        return List.of(seca(1, "300", "2", LOCAL_R), seca(2, "200", "5", LOCAL_P));
    }

    @Test
    void planejaViagemComTotaisPercentualERoteiro() {
        Viagem v = duasCargas();

        assertThat(v.getStatus()).isEqualTo(StatusViagem.PLANEJADA);
        assertThat(v.getCodigoViagem()).isEqualTo("VG-1");
        assertThat(v.getPesoTotalKg()).isEqualByComparingTo("500");
        assertThat(v.getVolumeTotalM3()).isEqualByComparingTo("7");
        assertThat(v.getCapacidadeUtilizadaPct()).isEqualByComparingTo("70.00");
        assertThat(v.idsPedidosAtivos()).containsExactlyInAnyOrder(1L, 2L);
        assertThat(v.getParadas()).extracting(p -> p.getTipo() + ":" + p.getIdEndereco())
                .containsExactly("ENTREGA:2", "ENTREGA:4");
        assertThat(v.getParadas()).allMatch(p -> p.getStatus() == StatusParada.PENDENTE
                && p.getSequencia() == null && p.sequenciaEfetiva() == p.getSequenciaSugerida());
        assertThat(v.getVinculos()).allMatch(x -> x.getParadaEntrega() != null && x.isAtivo());
        assertThat(v.getVinculos().get(0).getParadaEntrega().getIdEndereco()).isEqualTo(4L);
        assertThat(v.getDistanciaPrevistaKm()).isPositive();
        assertThat(v.kmPrevistoArredondado())
                .isEqualTo(v.getDistanciaPrevistaKm().setScale(0, java.math.RoundingMode.HALF_UP).intValue());
        assertThat(v.snapshot()).containsEntry("codigo_viagem", "VG-1").containsEntry("status", "PLANEJADA")
                .containsEntry("pedidos", List.of(1L, 2L));
        Reflexao.invocarGetters(v);
        assertThat(v.getIdVeiculo()).isEqualTo(10L);
        assertThat(v.getIdMotorista()).isEqualTo(20L);
        assertThat(v.getIdCdOrigem()).isEqualTo(CD);
        assertThat(v.getIdUsuarioCriacao()).isEqualTo(30L);
        assertThat(v.getDataSaidaPrevista()).isEqualTo(SAIDA);
        assertThat(v.getDataCriacao()).isEqualTo(AGORA);
    }

    @Test
    void coletaForaDoCdGeraParadaDeColetaAntesDasEntregas() {
        Viagem v = planejar(carga(1, TipoCarga.SECA, "10", "1", LOCAL_Q, LOCAL_R));

        assertThat(v.paradasEmOrdem()).extracting(p -> p.getTipo().name()).containsExactly("COLETA", "ENTREGA");
    }

    @Test
    void exigeAoMenosUmPedidoEMesmoCdDeOrigem() {
        assertThatThrownBy(() -> Viagem.planejar("VG-1", dados(), List.of(), LOCAL_CD, CAPACIDADE, AGORA))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("ao menos um pedido");
        CargaDoPedido outroCd = new CargaDoPedido(7L, "PT-7", 99L, TipoCarga.SECA, BigDecimal.ONE, BigDecimal.ONE,
                LOCAL_CD, LOCAL_P);
        assertThatThrownBy(() -> Viagem.planejar("VG-1", dados(), List.of(outroCd), LOCAL_CD, CAPACIDADE, AGORA))
                .hasMessageContaining("PT-7").hasMessageContaining("outro centro");
    }

    @Test
    void aplicaCompatibilidadeECapacidadeAoPlanejar() {
        assertThatThrownBy(() -> planejar(carga(1, TipoCarga.PERIGOSA, "1", "1", LOCAL_CD, LOCAL_P),
                seca(2, "1", "1", LOCAL_Q))).hasMessageContaining("RN-06");
        assertThatThrownBy(() -> planejar(seca(1, "1001", "1", LOCAL_P))).hasMessageContaining("RN-04");
        assertThat(planejar(seca(1, "1000", "10", LOCAL_P)).getCapacidadeUtilizadaPct())
                .isEqualByComparingTo("100.00");
    }

    @Test
    void validaOsDadosObrigatorios() {
        List<CargaDoPedido> cargas = List.of(seca(1, "1", "1", LOCAL_P));
        List<DadosViagem> invalidos = List.of(
                new DadosViagem(null, 20L, CD, 30L, SAIDA), new DadosViagem(10L, null, CD, 30L, SAIDA),
                new DadosViagem(10L, 20L, null, 30L, SAIDA), new DadosViagem(10L, 20L, CD, null, SAIDA),
                new DadosViagem(10L, 20L, CD, 30L, null));
        for (DadosViagem d : invalidos) {
            assertThatThrownBy(() -> Viagem.planejar("VG-1", d, cargas, LOCAL_CD, CAPACIDADE, AGORA))
                    .isInstanceOf(RegraDeNegocioException.class);
        }
        assertThatThrownBy(() -> Viagem.planejar(" ", dados(), cargas, LOCAL_CD, CAPACIDADE, AGORA))
                .hasMessageContaining("Código da viagem");
    }

    @Test
    void cancelarPedidoRecalculaACapacidadeUtilizada() {
        Viagem v = duasCargas();

        v.removerPedido(1L);
        v.recalcular(List.of(seca(2, "200", "5", LOCAL_P)), LOCAL_CD, CAPACIDADE);

        assertThat(v.idsPedidosAtivos()).containsExactly(2L);
        assertThat(v.getPesoTotalKg()).isEqualByComparingTo("200");
        assertThat(v.getCapacidadeUtilizadaPct()).isEqualByComparingTo("50.00");
        assertThat(v.getParadas()).hasSize(1);
        assertThat(v.getVinculos()).hasSize(2);
        assertThat(v.getVinculos().get(0).isAtivo()).isFalse();
        assertThat(v.getVinculos().get(0).getParadaEntrega()).isNull();
        assertThat(v.getVinculos().get(1).getParadaEntrega()).isNotNull();
    }

    @Test
    void naoRemoveUmPedidoQueNaoEstaNaViagemOuJaSaiu() {
        Viagem v = duasCargas();
        v.removerPedido(1L);

        assertThatThrownBy(() -> v.removerPedido(1L)).hasMessageContaining("não está nesta viagem");
        assertThatThrownBy(() -> v.removerPedido(99L)).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void recalcularRespeitaCapacidadeECompatibilidadeDeNovo() {
        Viagem v = duasCargas();

        assertThatThrownBy(() -> v.recalcular(List.of(seca(1, "1001", "1", LOCAL_R)), LOCAL_CD, CAPACIDADE))
                .hasMessageContaining("RN-04");
        assertThatThrownBy(() -> v.recalcular(List.of(carga(1, TipoCarga.PERIGOSA, "1", "1", LOCAL_CD, LOCAL_R),
                seca(2, "1", "1", LOCAL_P)), LOCAL_CD, CAPACIDADE)).hasMessageContaining("RN-06");
    }

    @Test
    void viagemSemPedidosAtivosFicaVaziaMasNaoInicia() {
        Viagem v = planejar(seca(1, "300", "2", LOCAL_R));
        v.removerPedido(1L);
        v.recalcular(List.of(), LOCAL_CD, CAPACIDADE);

        assertThat(v.getCapacidadeUtilizadaPct()).isEqualByComparingTo("0");
        assertThat(v.getParadas()).isEmpty();
        assertThatThrownBy(() -> v.iniciar(AGORA)).hasMessageContaining("não tem pedidos ativos");
    }

    @Test
    void reordenaAsParadasPendentesPreservandoASugestao() {
        Viagem v = duasCargas();
        List<Long> ids = v.getParadas().stream().map(ParadaViagem::getId).toList();
        BigDecimal distanciaSugerida = v.getDistanciaPrevistaKm();

        v.reordenar(List.of(ids.get(1), ids.get(0)), cargasDuas(), LOCAL_CD);

        assertThat(v.paradasEmOrdem()).extracting(ParadaViagem::getId).containsExactly(ids.get(1), ids.get(0));
        assertThat(v.paradasEmOrdem()).extracting(ParadaViagem::getSequenciaSugerida).containsExactly(2, 1);
        assertThat(v.getDistanciaPrevistaKm()).isGreaterThan(distanciaSugerida);
        assertThat(v.paradasEmOrdem().get(1).getDataChegadaPrevista())
                .isAfter(v.paradasEmOrdem().get(0).getDataChegadaPrevista());
    }

    @Test
    void reordenacaoExigeExatamenteAsParadasPendentes() {
        Viagem v = duasCargas();
        List<Long> ids = v.getParadas().stream().map(ParadaViagem::getId).toList();

        assertThatThrownBy(() -> v.reordenar(List.of(ids.get(0)), cargasDuas(), LOCAL_CD))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("exatamente");
        assertThatThrownBy(() -> v.reordenar(List.of(ids.get(0), 999L), cargasDuas(), LOCAL_CD))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> v.reordenar(List.of(ids.get(0), ids.get(0)), cargasDuas(), LOCAL_CD))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void reordenacaoIgnoraParadasJaConcluidas() {
        Viagem v = duasCargas();
        ParadaViagem concluida = v.getParadas().get(0);
        Reflexao.definir(concluida, "status", StatusParada.CONCLUIDA);
        Long pendente = v.getParadas().get(1).getId();

        v.reordenar(List.of(pendente), cargasDuas(), LOCAL_CD);

        assertThat(v.getParadas().get(1).getSequencia()).isEqualTo(1);
        concluida.cancelar();
        assertThat(concluida.getStatus()).isEqualTo(StatusParada.CONCLUIDA);
    }

    @Test
    void iniciaViagemPlanejadaAceitandoASugestaoQuandoNaoHaOrdemManual() {
        Viagem v = duasCargas();
        List<Long> ids = v.getParadas().stream().map(ParadaViagem::getId).toList();
        v.reordenar(List.of(ids.get(1), ids.get(0)), cargasDuas(), LOCAL_CD);
        Reflexao.definir(v.getParadas().get(0), "sequencia", null);

        v.iniciar(AGORA);

        assertThat(v.getStatus()).isEqualTo(StatusViagem.EM_ROTA);
        assertThat(v.getDataInicioReal()).isEqualTo(AGORA);
        assertThat(v.getParadas()).allMatch(p -> p.getSequencia() != null);
        assertThat(v.getParadas().get(0).getSequencia()).isEqualTo(v.getParadas().get(0).getSequenciaSugerida());
    }

    @Test
    void viagemEmRotaNaoPodeSerAlterada() {
        Viagem v = duasCargas();
        v.iniciar(AGORA);
        List<Long> ids = v.getParadas().stream().map(ParadaViagem::getId).toList();

        assertThatThrownBy(() -> v.iniciar(AGORA)).hasMessageContaining("EM_ROTA");
        assertThatThrownBy(v::cancelar).hasMessageContaining("não pode ser cancelada");
        assertThatThrownBy(() -> v.removerPedido(1L)).hasMessageContaining("não pode ser alterada");
        assertThatThrownBy(() -> v.recalcular(cargasDuas(), LOCAL_CD, CAPACIDADE))
                .hasMessageContaining("recalculada");
        assertThatThrownBy(() -> v.reordenar(ids, cargasDuas(), LOCAL_CD)).hasMessageContaining("reordenada");
    }

    @Test
    void concluiSomenteViagemEmRota() {
        Viagem v = duasCargas();

        assertThatThrownBy(() -> v.concluir(FIM)).hasMessageContaining("PLANEJADA")
                .hasMessageContaining("exige EM_ROTA");
        v.iniciar(AGORA);
        v.concluir(FIM);

        assertThat(v.getStatus()).isEqualTo(StatusViagem.CONCLUIDA);
        assertThat(v.getDataFimReal()).isEqualTo(FIM);
        assertThatThrownBy(() -> v.concluir(FIM)).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void cancelaViagemPlanejadaLiberandoParadasEVinculos() {
        Viagem v = duasCargas();

        v.cancelar();

        assertThat(v.getStatus()).isEqualTo(StatusViagem.CANCELADA);
        assertThat(v.idsPedidosAtivos()).isEmpty();
        assertThat(v.getParadas()).allMatch(p -> p.getStatus() == StatusParada.CANCELADA);
        assertThatThrownBy(v::cancelar).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> v.iniciar(AGORA)).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void construtoresVaziosDoJpaCriamInstancias() {
        assertThat(Reflexao.instanciarVazio(Viagem.class)).isInstanceOf(Viagem.class);
        assertThat(Reflexao.instanciarVazio(ParadaViagem.class)).isInstanceOf(ParadaViagem.class);
        assertThat(Reflexao.instanciarVazio(VinculoPedido.class)).isInstanceOf(VinculoPedido.class);
        Reflexao.invocarGetters(duasCargas().getParadas().get(0));
        Reflexao.invocarGetters(duasCargas().getVinculos().get(0));
        assertThat(duasCargas().getVinculos().get(0).getViagem()).isNotNull();
    }
}
