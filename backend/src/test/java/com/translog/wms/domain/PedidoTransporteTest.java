package com.translog.wms.domain;

import static com.translog.wms.domain.FixturesWms.AGORA;
import static com.translog.wms.domain.FixturesWms.JANELA_FIM;
import static com.translog.wms.domain.FixturesWms.JANELA_INICIO;
import static com.translog.wms.domain.FixturesWms.dadosPedido;
import static com.translog.wms.domain.FixturesWms.endereco;
import static com.translog.wms.domain.FixturesWms.item;
import static com.translog.wms.domain.FixturesWms.parte;
import static com.translog.wms.domain.FixturesWms.pedido;
import static com.translog.wms.domain.FixturesWms.pedidoEm;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.ConflitoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.TipoCarga;
import com.translog.testes.Reflexao;
import com.translog.wms.domain.ItemCarga.DadosItem;
import com.translog.wms.domain.PedidoTransporte.DadosPedido;

class PedidoTransporteTest {

    private static PedidoTransporte novo(DadosPedido dados, Parte tomadora) {
        return new PedidoTransporte("PT-1", 5L, 1L, 7L, dados, endereco(1L), endereco(2L), parte(), parte(),
                tomadora, AGORA);
    }

    private static DadosPedido dados(Tomador tomador, Instant inicio, Instant fim, List<DadosItem> itens) {
        return new DadosPedido(TipoCarga.REFRIGERADA, inicio, fim, tomador, itens);
    }

    @Test
    void pedidoNasceAguardandoConsolidacaoComTotaisDosItens() {
        PedidoTransporte p = pedido();

        assertThat(p.getStatus()).isEqualTo(StatusPedido.AGUARDANDO_CONSOLIDACAO);
        assertThat(p.getPesoTotalKg()).isEqualByComparingTo("150");
        assertThat(p.getVolumeTotalM3()).isEqualByComparingTo("1.5");
        assertThat(p.getItens()).hasSize(2);
        assertThat(p.getTomador()).isEqualTo(Tomador.REMETENTE);
        assertThat(p.getParteTomadora()).isNull();
        assertThat(p.getPublicId()).isNotNull();
        assertThat(p.snapshot()).containsEntry("numero_pedido", "PT-1").containsEntry("status",
                "AGUARDANDO_CONSOLIDACAO").containsEntry("itens", 2).containsEntry("id_cd", 1L);
        Reflexao.invocarGetters(p);
        Reflexao.invocarGetters(p.getItens().get(0));
        assertThat(Reflexao.instanciarVazio(PedidoTransporte.class)).isInstanceOf(PedidoTransporte.class);
        assertThat(Reflexao.instanciarVazio(ItemCarga.class)).isInstanceOf(ItemCarga.class);
    }

    @Test
    void tomadorDiferenteDeRemetenteEDestinatarioExigeAParteTomadora() {
        List<DadosItem> itens = List.of(item("10", "1"));

        assertThatThrownBy(() -> novo(dados(Tomador.EXPEDIDOR, JANELA_INICIO, JANELA_FIM, itens), null))
                .hasMessageContaining("exige a parte tomadora");
        assertThatThrownBy(() -> novo(dados(Tomador.OUTRO, JANELA_INICIO, JANELA_FIM, itens), null))
                .isInstanceOf(RegraDeNegocioException.class);
        PedidoTransporte comParte = novo(dados(Tomador.RECEBEDOR, JANELA_INICIO, JANELA_FIM, itens), parte());
        assertThat(comParte.getParteTomadora()).isNotNull();
        PedidoTransporte destinatario = novo(dados(Tomador.DESTINATARIO, JANELA_INICIO, JANELA_FIM, itens), parte());
        assertThat(destinatario.getParteTomadora()).isNull();
    }

    @Test
    void janelaDeEntregaPrecisaSerValida() {
        List<DadosItem> itens = List.of(item("10", "1"));

        assertThatThrownBy(() -> novo(dados(Tomador.REMETENTE, JANELA_FIM, JANELA_INICIO, itens), null))
                .hasMessageContaining("começar antes de terminar");
        assertThatThrownBy(() -> novo(dados(Tomador.REMETENTE, JANELA_INICIO, JANELA_INICIO, itens), null))
                .hasMessageContaining("começar antes de terminar");
        assertThatThrownBy(() -> novo(dados(Tomador.REMETENTE, AGORA.minusSeconds(60), AGORA, itens), null))
                .hasMessageContaining("terminar no futuro");
        assertThat(novo(dados(Tomador.REMETENTE, AGORA, AGORA.plusSeconds(1), itens), null).getJanelaEntregaFim())
                .isEqualTo(AGORA.plusSeconds(1));
    }

    @Test
    void pedidoExigeCamposObrigatoriosEItens() {
        List<DadosItem> itens = List.of(item("10", "1"));

        assertThatThrownBy(() -> novo(new DadosPedido(null, JANELA_INICIO, JANELA_FIM, Tomador.REMETENTE, itens), null))
                .hasMessageContaining("Tipo de carga");
        assertThatThrownBy(() -> novo(new DadosPedido(TipoCarga.SECA, JANELA_INICIO, JANELA_FIM, null, itens), null))
                .hasMessageContaining("Tomador");
        assertThatThrownBy(() -> novo(dados(Tomador.REMETENTE, null, JANELA_FIM, itens), null))
                .hasMessageContaining("Início");
        assertThatThrownBy(() -> novo(dados(Tomador.REMETENTE, JANELA_INICIO, null, itens), null))
                .hasMessageContaining("Fim");
        assertThatThrownBy(() -> novo(dados(Tomador.REMETENTE, JANELA_INICIO, JANELA_FIM, List.of()), null))
                .hasMessageContaining("ao menos um item");
        assertThatThrownBy(() -> novo(dados(Tomador.REMETENTE, JANELA_INICIO, JANELA_FIM, null), null))
                .hasMessageContaining("ao menos um item");
    }

    @Test
    void pedidoExigeEnderecosPartesEIdentificadores() {
        DadosPedido d = dadosPedido(Tomador.REMETENTE, item("10", "1"));

        assertThatThrownBy(() -> new PedidoTransporte("PT", 5L, 1L, 7L, d, null, endereco(2L), parte(), parte(),
                null, AGORA)).hasMessageContaining("origem");
        assertThatThrownBy(() -> new PedidoTransporte("PT", 5L, 1L, 7L, d, endereco(1L), null, parte(), parte(),
                null, AGORA)).hasMessageContaining("destino");
        assertThatThrownBy(() -> new PedidoTransporte("PT", 5L, 1L, 7L, d, endereco(1L), endereco(2L), null,
                parte(), null, AGORA)).hasMessageContaining("Remetente");
        assertThatThrownBy(() -> new PedidoTransporte("PT", 5L, 1L, 7L, d, endereco(1L), endereco(2L), parte(),
                null, null, AGORA)).hasMessageContaining("Destinatário");
        assertThatThrownBy(() -> new PedidoTransporte(" ", 5L, 1L, 7L, d, endereco(1L), endereco(2L), parte(),
                parte(), null, AGORA)).hasMessageContaining("Número");
        assertThatThrownBy(() -> new PedidoTransporte("PT", null, 1L, 7L, d, endereco(1L), endereco(2L), parte(),
                parte(), null, AGORA)).hasMessageContaining("Cliente");
        assertThatThrownBy(() -> new PedidoTransporte("PT", 5L, null, 7L, d, endereco(1L), endereco(2L), parte(),
                parte(), null, AGORA)).hasMessageContaining("Centro");
        assertThatThrownBy(() -> new PedidoTransporte("PT", 5L, 1L, null, d, endereco(1L), endereco(2L), parte(),
                parte(), null, AGORA)).hasMessageContaining("Usuário");
    }

    @Test
    void itensSaoValidados() {
        DadosItem valido = item("10", "1");
        BigDecimal um = BigDecimal.ONE;
        List<DadosItem> invalidos = List.of(new DadosItem(" ", 1, um, um, um), new DadosItem("x", 0, um, um, um),
                new DadosItem("x", null, um, um, um), new DadosItem("x", 1, BigDecimal.ZERO, um, um),
                new DadosItem("x", 1, um, BigDecimal.ZERO, um), new DadosItem("x", 1, um, um, um.negate()));
        for (DadosItem invalido : invalidos) {
            assertThatThrownBy(() -> novo(dados(Tomador.REMETENTE, JANELA_INICIO, JANELA_FIM,
                    List.of(valido, invalido)), null)).isInstanceOf(RegraDeNegocioException.class);
        }
        assertThat(novo(dados(Tomador.REMETENTE, JANELA_INICIO, JANELA_FIM,
                List.of(new DadosItem("x", 1, um, um, BigDecimal.ZERO))), null).getItens()).hasSize(1);
    }

    @Test
    void editaPedidoAguardandoOuConsolidadoEAtualizaTotais() {
        PedidoTransporte p = pedido();
        p.editar(dadosPedido(Tomador.REMETENTE, item("700", "2")), endereco(8L), endereco(9L), parte(), parte(),
                null, AGORA);

        assertThat(p.getPesoTotalKg()).isEqualByComparingTo("700");
        assertThat(p.getItens()).hasSize(1);
        assertThat(p.getOrigem().getId()).isEqualTo(8L);

        PedidoTransporte consolidado = pedidoEm(StatusPedido.CONSOLIDADO);
        consolidado.editar(dadosPedido(Tomador.REMETENTE, item("5", "1")), endereco(8L), endereco(9L), parte(),
                parte(), null, AGORA);
        assertThat(consolidado.getPesoTotalKg()).isEqualByComparingTo("5");
    }

    @Test
    void pedidoEmRotaTemOrigemDestinoEItensBloqueados() {
        PedidoTransporte p = pedidoEm(StatusPedido.EM_ROTA);

        assertThatThrownBy(() -> p.editar(dadosPedido(Tomador.REMETENTE, item("5", "1")), endereco(8L), endereco(9L),
                parte(), parte(), null, AGORA)).hasMessageContaining("RN-03").hasMessageContaining("bloqueados");
        assertThatThrownBy(p::cancelar).hasMessageContaining("em rota");
        assertThat(p.getPesoTotalKg()).isEqualByComparingTo("150");
    }

    @Test
    void pedidoFinalizadoOuCanceladoNaoEditaNemCancela() {
        for (StatusPedido status : List.of(StatusPedido.ENTREGUE, StatusPedido.AVARIADO, StatusPedido.DEVOLVIDO,
                StatusPedido.CANCELADO)) {
            PedidoTransporte p = pedidoEm(status);
            assertThatThrownBy(() -> p.editar(dadosPedido(Tomador.REMETENTE, item("5", "1")), endereco(8L),
                    endereco(9L), parte(), parte(), null, AGORA)).hasMessageContaining(status.name());
            assertThatThrownBy(p::cancelar).hasMessageContaining(status.name());
        }
    }

    @Test
    void cancelaAteAntesDeEmRota() {
        PedidoTransporte aguardando = pedido();
        PedidoTransporte consolidado = pedidoEm(StatusPedido.CONSOLIDADO);

        aguardando.cancelar();
        consolidado.cancelar();

        assertThat(aguardando.getStatus()).isEqualTo(StatusPedido.CANCELADO);
        assertThat(consolidado.getStatus()).isEqualTo(StatusPedido.CANCELADO);
    }

    @Test
    void soUmaViagemConsolidaOPedido() {
        PedidoTransporte p = pedido();

        p.consolidar();

        assertThat(p.getStatus()).isEqualTo(StatusPedido.CONSOLIDADO);
        assertThatThrownBy(p::consolidar).isInstanceOf(ConflitoException.class)
                .hasMessageContaining("já está consolidado");
        assertThatThrownBy(pedidoEm(StatusPedido.EM_ROTA)::consolidar).isInstanceOf(ConflitoException.class);
        assertThatThrownBy(pedidoEm(StatusPedido.CANCELADO)::consolidar)
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("CANCELADO para CONSOLIDADO");
        assertThatThrownBy(pedidoEm(StatusPedido.ENTREGUE)::consolidar).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void cicloDeVidaCompletoDoPedido() {
        PedidoTransporte entregue = pedido();
        entregue.consolidar();
        entregue.liberarConsolidacao();
        assertThat(entregue.getStatus()).isEqualTo(StatusPedido.AGUARDANDO_CONSOLIDACAO);
        entregue.consolidar();
        entregue.iniciarRota();
        entregue.registrarEntrega();
        assertThat(entregue.getStatus()).isEqualTo(StatusPedido.ENTREGUE);

        PedidoTransporte avariado = pedidoEm(StatusPedido.EM_ROTA);
        avariado.registrarAvaria();
        assertThat(avariado.getStatus()).isEqualTo(StatusPedido.AVARIADO);

        PedidoTransporte devolvido = pedidoEm(StatusPedido.EM_ROTA);
        devolvido.registrarDevolucao();
        assertThat(devolvido.getStatus()).isEqualTo(StatusPedido.DEVOLVIDO);
    }

    @Test
    void transicoesForaDoFluxoSaoRecusadas() {
        assertThatThrownBy(() -> pedido().iniciarRota()).hasMessageContaining("Transição de status inválida");
        assertThatThrownBy(() -> pedido().registrarEntrega()).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> pedido().registrarAvaria()).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> pedido().registrarDevolucao()).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> pedido().liberarConsolidacao()).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> pedidoEm(StatusPedido.EM_ROTA).liberarConsolidacao())
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void statusDoPedidoDefineAsTransicoesPermitidas() {
        assertThat(StatusPedido.AGUARDANDO_CONSOLIDACAO.proximos())
                .containsExactlyInAnyOrder(StatusPedido.CONSOLIDADO, StatusPedido.CANCELADO);
        assertThat(StatusPedido.CONSOLIDADO.proximos()).containsExactlyInAnyOrder(
                StatusPedido.AGUARDANDO_CONSOLIDACAO, StatusPedido.EM_ROTA, StatusPedido.CANCELADO);
        assertThat(StatusPedido.EM_ROTA.proximos()).containsExactlyInAnyOrder(StatusPedido.ENTREGUE,
                StatusPedido.AVARIADO, StatusPedido.DEVOLVIDO);
        for (StatusPedido final_ : Set.of(StatusPedido.ENTREGUE, StatusPedido.AVARIADO, StatusPedido.DEVOLVIDO,
                StatusPedido.CANCELADO)) {
            assertThat(final_.proximos()).isEmpty();
        }
        assertThat(EnumSet.allOf(StatusPedido.class).stream().filter(StatusPedido::antesDeEmRota))
                .containsExactlyInAnyOrder(StatusPedido.AGUARDANDO_CONSOLIDACAO, StatusPedido.CONSOLIDADO);
        assertThat(StatusPedido.EM_ROTA.podeIrPara(StatusPedido.CANCELADO)).isFalse();
        assertThat(StatusPedido.CONSOLIDADO.podeIrPara(StatusPedido.CANCELADO)).isTrue();
    }
}
