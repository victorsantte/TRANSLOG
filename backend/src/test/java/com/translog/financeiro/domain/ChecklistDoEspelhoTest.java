package com.translog.financeiro.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.financeiro.domain.ChecklistDoEspelho.DadosParaChecklist;
import com.translog.financeiro.domain.ChecklistDoEspelho.Gravidade;
import com.translog.financeiro.domain.ChecklistDoEspelho.ItemChecklist;
import com.translog.financeiro.domain.ChecklistDoEspelho.ParteParaChecklist;
import com.translog.financeiro.domain.ChecklistDoEspelho.PedidoParaChecklist;
import com.translog.financeiro.domain.ChecklistDoEspelho.Pendencia;

class ChecklistDoEspelhoTest {

    private static ParteParaChecklist parteCompleta(String papel) {
        return new ParteParaChecklist(papel, "12.345.678/0001-99", "Razão Social", "São Paulo", "SP", "01310-100");
    }

    private static PedidoParaChecklist pedidoCompleto(String numero) {
        return new PedidoParaChecklist(numero, List.of(parteCompleta("REMETENTE"), parteCompleta("DESTINATARIO")),
                new BigDecimal("100"), new BigDecimal("5000"), new BigDecimal("250"));
    }

    private static DadosParaChecklist dadosCompletos() {
        return new DadosParaChecklist(true, true, "ABC1D23", "João Motorista", List.of(pedidoCompleto("PED-1")));
    }

    @Test
    void semPendenciasQuandoTudoPreenchido() {
        List<Pendencia> pendencias = ChecklistDoEspelho.avaliar(dadosCompletos());

        assertThat(pendencias).isEmpty();
    }

    @Test
    void pendenciaCiot() {
        var dados = new DadosParaChecklist(false, true, "X", "Nome", List.of(pedidoCompleto("P1")));

        assertThat(ChecklistDoEspelho.avaliar(dados)).anyMatch(p -> p.item() == ItemChecklist.CIOT);
    }

    @Test
    void pendenciaValePedagio() {
        var dados = new DadosParaChecklist(true, false, "X", "Nome", List.of(pedidoCompleto("P1")));

        assertThat(ChecklistDoEspelho.avaliar(dados)).anyMatch(p -> p.item() == ItemChecklist.VALE_PEDAGIO);
    }

    @Test
    void pendenciaVeiculo() {
        var dados = new DadosParaChecklist(true, true, "  ", "Nome", List.of(pedidoCompleto("P1")));

        assertThat(ChecklistDoEspelho.avaliar(dados)).anyMatch(p -> p.item() == ItemChecklist.VEICULO);
    }

    @Test
    void pendenciaMotorista() {
        var dados = new DadosParaChecklist(true, true, "ABC1234", null, List.of(pedidoCompleto("P1")));

        assertThat(ChecklistDoEspelho.avaliar(dados)).anyMatch(p -> p.item() == ItemChecklist.MOTORISTA);
    }

    @Test
    void pendenciaCargaSemPedidos() {
        var dados = new DadosParaChecklist(true, true, "ABC1234", "Nome", List.of());

        assertThat(ChecklistDoEspelho.avaliar(dados))
                .anyMatch(p -> p.item() == ItemChecklist.CARGA && p.descricao().contains("não tem pedidos"));
    }

    @Test
    void pendenciaPartesComCamposFaltando() {
        var parteIncompleta = new ParteParaChecklist("TOMADOR", "", "Nome", "Cidade", "UF", "CEP");
        var pedido = new PedidoParaChecklist("PED-X", List.of(parteIncompleta), BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.ONE);
        var dados = new DadosParaChecklist(true, true, "ABC1234", "Nome", List.of(pedido));

        assertThat(ChecklistDoEspelho.avaliar(dados)).anyMatch(
                p -> p.item() == ItemChecklist.PARTES && p.descricao().contains("documento"));
    }

    @Test
    void pendenciasDeCargaEPorPedido() {
        var pedido = new PedidoParaChecklist("PED-Y", List.of(parteCompleta("REMETENTE")), null, BigDecimal.ZERO,
                null);
        var dados = new DadosParaChecklist(true, true, "ABC1234", "Nome", List.of(pedido));

        List<Pendencia> pendencias = ChecklistDoEspelho.avaliar(dados);

        assertThat(pendencias).anyMatch(p -> p.item() == ItemChecklist.CARGA && p.descricao().contains("peso"));
        assertThat(pendencias).anyMatch(p -> p.item() == ItemChecklist.CARGA && p.descricao().contains("mercadoria"));
        assertThat(pendencias).anyMatch(p -> p.item() == ItemChecklist.FRETE && p.gravidade() == Gravidade.AVISO);
        assertThat(pendencias).anyMatch(p -> p.item() == ItemChecklist.CARGA && p.gravidade() == Gravidade.BLOQUEANTE);
    }

    @Test
    void freteNaoBloqueiaECiotBloqueiaListandoCadaItem() {
        var soFrete = new Pendencia(ItemChecklist.FRETE, "Pedido PED-1: frete não calculado", Gravidade.AVISO);
        var ciot = new Pendencia(ItemChecklist.CIOT, "CIOT não registrado", Gravidade.BLOQUEANTE);
        var vale = new Pendencia(ItemChecklist.VALE_PEDAGIO, "Vale-pedágio não registrado", Gravidade.BLOQUEANTE);

        assertThat(ChecklistDoEspelho.bloqueia(List.of())).isFalse();
        assertThat(ChecklistDoEspelho.textoBloqueio(List.of())).isEmpty();
        assertThat(ChecklistDoEspelho.bloqueia(List.of(soFrete))).isFalse();
        assertThat(ChecklistDoEspelho.textoBloqueio(List.of(soFrete))).isEmpty();
        assertThat(ChecklistDoEspelho.bloqueia(List.of(soFrete, ciot))).isTrue();
        assertThat(ChecklistDoEspelho.textoBloqueio(List.of(soFrete, ciot, vale)))
                .isEqualTo("CIOT não registrado; Vale-pedágio não registrado");
    }
}