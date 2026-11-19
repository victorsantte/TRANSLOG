package com.translog.rastreabilidade.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.testes.Reflexao;

class SlaPedidoTest {

    private static final Instant INICIO = Instant.parse("2026-06-15T00:00:00Z");
    private static final int PRAZO_HORAS = 10;
    private static final Instant LIMITE = INICIO.plus(Duration.ofHours(PRAZO_HORAS));
    private static final BigDecimal ALERTA = new BigDecimal("20");

    private static SlaPedido sla() {
        return SlaPedido.iniciar(1L, 2L, INICIO, PRAZO_HORAS, ALERTA, INICIO);
    }

    @Test
    void iniciaNoPrazoComTodoOTempoRestante() {
        SlaPedido sla = sla();

        assertThat(sla.getStatus()).isEqualTo(StatusSla.NO_PRAZO);
        assertThat(sla.getPrazoLimite()).isEqualTo(LIMITE);
        assertThat(sla.getTempoRestantePct()).isEqualByComparingTo("100");
        assertThat(sla.getDataEntregaReal()).isNull();
        assertThat(sla.isEntregueNoPrazo()).isFalse();
        assertThat(sla.getIdPedido()).isEqualTo(1L);
        assertThat(sla.getIdContrato()).isEqualTo(2L);
        assertThat(sla.getDataAtualizacao()).isEqualTo(INICIO);
        assertThat(sla.snapshot()).containsEntry("status", "NO_PRAZO").containsEntry("id_pedido", 1L);
    }

    @Test
    void exigePedidoContratoInicioEPrazoPositivo() {
        assertThatThrownBy(() -> SlaPedido.iniciar(null, 2L, INICIO, 1, ALERTA, INICIO))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> SlaPedido.iniciar(1L, null, INICIO, 1, ALERTA, INICIO))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> SlaPedido.iniciar(1L, 2L, null, 1, ALERTA, INICIO))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> SlaPedido.iniciar(1L, 2L, INICIO, 0, ALERTA, INICIO))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("maior que zero");
    }

    @Test
    void recalculoSemMudancaNaoAlerta() {
        SlaPedido sla = sla();

        assertThat(sla.recalcular(INICIO.plus(Duration.ofHours(5)), PRAZO_HORAS, ALERTA)).isFalse();
        assertThat(sla.getStatus()).isEqualTo(StatusSla.NO_PRAZO);
        assertThat(sla.getTempoRestantePct()).isEqualByComparingTo("50");
    }

    @Test
    void alertaAoEntrarEmRiscoUmaUnicaVez() {
        SlaPedido sla = sla();
        Instant risco = INICIO.plus(Duration.ofHours(9));

        assertThat(sla.recalcular(risco, PRAZO_HORAS, ALERTA)).isTrue();
        assertThat(sla.getStatus()).isEqualTo(StatusSla.EM_RISCO);
        assertThat(sla.recalcular(risco.plusSeconds(60), PRAZO_HORAS, ALERTA)).isFalse();
        assertThat(sla.getDataAtualizacao()).isEqualTo(risco.plusSeconds(60));
    }

    @Test
    void alertaAoVencerOPrazo() {
        SlaPedido sla = sla();
        sla.recalcular(INICIO.plus(Duration.ofHours(9)), PRAZO_HORAS, ALERTA);

        assertThat(sla.recalcular(LIMITE.plusSeconds(1), PRAZO_HORAS, ALERTA)).isTrue();
        assertThat(sla.getStatus()).isEqualTo(StatusSla.VIOLADO);
        assertThat(sla.getTempoRestantePct()).isEqualByComparingTo("0");
        assertThat(sla.recalcular(LIMITE.plusSeconds(2), PRAZO_HORAS, ALERTA)).isFalse();
    }

    @Test
    void voltarAoPrazoPorMudancaDeAlertaNaoDisparaAlerta() {
        SlaPedido sla = sla();
        Instant agora = INICIO.plus(Duration.ofHours(9));
        sla.recalcular(agora, PRAZO_HORAS, ALERTA);

        assertThat(sla.recalcular(agora, PRAZO_HORAS, new BigDecimal("5"))).isFalse();
        assertThat(sla.getStatus()).isEqualTo(StatusSla.NO_PRAZO);
    }

    @Test
    void entregaNoLimiteExatoConcluiNoPrazo() {
        SlaPedido sla = sla();

        sla.concluir(LIMITE, true);

        assertThat(sla.getStatus()).isEqualTo(StatusSla.CONCLUIDO);
        assertThat(sla.getDataEntregaReal()).isEqualTo(LIMITE);
        assertThat(sla.isEntregueNoPrazo()).isTrue();
        assertThat(sla.getTempoRestantePct()).isNull();
        assertThat(sla.getDataAtualizacao()).isEqualTo(LIMITE);
    }

    @Test
    void entregaDepoisDoLimiteConcluiForaDoPrazo() {
        SlaPedido sla = sla();

        sla.concluir(LIMITE.plusSeconds(1), true);

        assertThat(sla.getStatus()).isEqualTo(StatusSla.CONCLUIDO);
        assertThat(sla.isEntregueNoPrazo()).isFalse();
    }

    @Test
    void avariaEDevolucaoConcluemMasNaoContamComoEntregaNoPrazo() {
        SlaPedido sla = sla();

        sla.concluir(INICIO.plusSeconds(60), false);

        assertThat(sla.getStatus()).isEqualTo(StatusSla.CONCLUIDO);
        assertThat(sla.isEntregueNoPrazo()).isFalse();
    }

    @Test
    void slaConcluidoNaoMudaNemConcluiDeNovo() {
        SlaPedido sla = sla();
        sla.concluir(INICIO.plusSeconds(60), true);

        assertThat(sla.recalcular(LIMITE.plusSeconds(1), PRAZO_HORAS, ALERTA)).isFalse();
        assertThat(sla.getStatus()).isEqualTo(StatusSla.CONCLUIDO);
        assertThatThrownBy(() -> sla.concluir(LIMITE, true)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("já está concluído");
        assertThatThrownBy(() -> sla().concluir(null, true)).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void atrasoSoValeParaSlaConcluidoDepoisDoPrazo() {
        assertThat(sla().atrasada()).isFalse();

        SlaPedido noPrazo = sla();
        noPrazo.concluir(LIMITE, true);
        assertThat(noPrazo.atrasada()).isFalse();

        SlaPedido tarde = sla();
        tarde.concluir(LIMITE.plusSeconds(1), true);
        assertThat(tarde.atrasada()).isTrue();
    }

    @Test
    void construtorVazioEGettersParaMapeamento() {
        Reflexao.invocarGetters(sla());
        assertThat(Reflexao.instanciarVazio(SlaPedido.class)).isInstanceOf(SlaPedido.class);
    }
}
