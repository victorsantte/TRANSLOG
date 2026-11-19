package com.translog.financeiro.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.financeiro.domain.CalculoDeFaturamento.ItemDeFrete;
import com.translog.financeiro.domain.CalculoDeFaturamento.Totais;
import com.translog.financeiro.domain.DocumentoFiscal.DadosDocumento;
import com.translog.testes.ChavesFiscais;
import com.translog.testes.Reflexao;

class FinanceiroEntidadesTest {

    private static final Instant AGORA = Instant.parse("2026-06-15T12:00:00Z");

    private static DadosDocumento dados(TipoDocumentoFiscal tipo, Long idPedido) {
        return new DadosDocumento(tipo, "1", 42, ChavesFiscais.proxima(tipo.modelo()), "PROT", AGORA, null,
                new BigDecimal("1000.00"), 1L, idPedido, tipo.exigeXml() ? 99L : null);
    }

    @Test
    void custoViagemDieselRealizadoESnapshot() {
        CustoViagem custo = new CustoViagem(1L, TipoCusto.DIESEL, "Diesel viagem", new BigDecimal("120.5"),
                new BigDecimal("800.00"), AGORA);

        assertThat(custo.realizado()).isFalse();
        custo.registrarRealizado(new BigDecimal("750.30"));
        assertThat(custo.realizado()).isTrue();
        assertThat(custo.getConsumoDieselLitros()).isEqualByComparingTo("120.50");

        assertThatThrownBy(() -> custo.registrarRealizado(BigDecimal.ONE))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(
                () -> new CustoViagem(1L, TipoCusto.PEDAGIO, "x".repeat(151), null, BigDecimal.ONE, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new CustoViagem(1L, TipoCusto.PEDAGIO, "Pedágio", new BigDecimal("10"), BigDecimal.ONE,
                AGORA)).isInstanceOf(RegraDeNegocioException.class);

        CustoViagem dieselSemConsumo = new CustoViagem(2L, TipoCusto.DIESEL, "Diesel estimado", null,
                new BigDecimal("400"), AGORA);
        assertThat(dieselSemConsumo.getConsumoDieselLitros()).isNull();

        Reflexao.invocarGetters(custo);
        assertThat(custo.snapshot()).containsEntry("tipo", "DIESEL");
        assertThat(Reflexao.instanciarVazio(CustoViagem.class)).isInstanceOf(CustoViagem.class);
    }

    @Test
    void faturamentoEmitirCancelarEItens() {
        Totais totais = CalculoDeFaturamento.calcular(
                List.of(new ItemDeFrete(1L, "Pedido 1", new BigDecimal("200"), false)), BigDecimal.ZERO);
        Faturamento f = Faturamento.emitir("FAT-001", 1L, 2L, 3L, 4L, totais,
                List.of(new ItemDeFrete(1L, "Pedido 1", new BigDecimal("200"), false)), AGORA);

        assertThat(f.getStatus()).isEqualTo(StatusFaturamento.EMITIDO);
        assertThat(f.getItens()).hasSize(1);
        Reflexao.invocarGetters(f);
        Reflexao.invocarGetters(f.getItens().get(0));

        f.cancelar(AGORA.plusSeconds(60));
        assertThat(f.getStatus()).isEqualTo(StatusFaturamento.CANCELADO);
        assertThatThrownBy(() -> f.cancelar(AGORA)).isInstanceOf(RegraDeNegocioException.class);
        assertThat(f.snapshot()).containsEntry("numero_faturamento", "FAT-001");
        assertThat(Reflexao.instanciarVazio(Faturamento.class)).isInstanceOf(Faturamento.class);
        assertThat(Reflexao.instanciarVazio(ItemFaturamento.class)).isInstanceOf(ItemFaturamento.class);
    }

    @Test
    void lancamentoReceberPagarLiquidarEAtraso() {
        LancamentoFinanceiro receber = LancamentoFinanceiro.receber("Faturamento 1", new BigDecimal("500"),
                LocalDate.of(2026, 7, 1), 10L, AGORA);
        LancamentoFinanceiro pagar = LancamentoFinanceiro.pagar("Custo diesel", new BigDecimal("300"),
                LocalDate.of(2026, 6, 20), 5L, AGORA);

        Reflexao.invocarGetters(receber);
        Reflexao.invocarGetters(pagar);

        assertThat(receber.liquidado()).isFalse();
        assertThat(pagar.liquidado()).isFalse();
        receber.liquidar(LocalDate.of(2026, 7, 5));
        assertThat(receber.getStatus()).isEqualTo(StatusLancamento.RECEBIDO);
        assertThat(receber.liquidado()).isTrue();
        assertThatThrownBy(() -> receber.liquidar(LocalDate.now())).isInstanceOf(RegraDeNegocioException.class);

        pagar.liquidar(LocalDate.of(2026, 6, 21));
        assertThat(pagar.getStatus()).isEqualTo(StatusLancamento.PAGO);

        LancamentoFinanceiro pendente = LancamentoFinanceiro.pagar("Outro", BigDecimal.TEN,
                LocalDate.of(2026, 1, 1), 1L, AGORA);
        assertThat(pendente.atualizarAtraso(LocalDate.of(2026, 6, 15))).isTrue();
        assertThat(pendente.getStatus()).isEqualTo(StatusLancamento.ATRASADO);
        assertThat(pendente.atualizarAtraso(LocalDate.of(2026, 12, 1))).isFalse();

        LancamentoFinanceiro aindaNoPrazo = LancamentoFinanceiro.receber("Futuro", BigDecimal.ONE,
                LocalDate.of(2026, 12, 31), 2L, AGORA);
        assertThat(aindaNoPrazo.atualizarAtraso(LocalDate.of(2026, 6, 15))).isFalse();
        assertThat(aindaNoPrazo.getStatus()).isEqualTo(StatusLancamento.PENDENTE);

        assertThat(pagar.liquidado()).isTrue();

        assertThat(receber.snapshot()).containsEntry("tipo", "RECEBER");
        assertThat(Reflexao.instanciarVazio(LancamentoFinanceiro.class)).isInstanceOf(LancamentoFinanceiro.class);
    }

    @Test
    void documentoFiscalNfeCteEMdfe() {
        DocumentoFiscal nfe = new DocumentoFiscal(dados(TipoDocumentoFiscal.NFE, 100L), null);
        DocumentoFiscal cte = new DocumentoFiscal(dados(TipoDocumentoFiscal.CTE, 100L), 1L);
        DocumentoFiscal mdfe = new DocumentoFiscal(dados(TipoDocumentoFiscal.MDFE, null), 1L);

        Reflexao.invocarGetters(nfe);
        Reflexao.invocarGetters(cte);
        Reflexao.invocarGetters(mdfe);

        assertThat(nfe.valido()).isTrue();
        assertThat(nfe.getDataAutorizacao()).isEqualTo(AGORA);
        assertThat(nfe.getModelo()).isEqualTo("55");

        nfe.vincularFilho(cte);
        cte.vincularFilho(mdfe);
        assertThat(nfe.getFilhos()).contains(cte);

        assertThatThrownBy(() -> cte.vincularFilho(cte)).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> nfe.vincularFilho(mdfe)).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> nfe.vincularFilho(cte)).isInstanceOf(RegraDeNegocioException.class);

        DocumentoFiscal cteLivre = new DocumentoFiscal(dados(TipoDocumentoFiscal.CTE, 200L), null);
        cteLivre.cancelar();
        DocumentoFiscal nfe2 = new DocumentoFiscal(dados(TipoDocumentoFiscal.NFE, 200L), null);
        assertThatThrownBy(() -> nfe2.vincularFilho(cteLivre)).isInstanceOf(RegraDeNegocioException.class);

        nfe.cancelar();
        assertThat(nfe.valido()).isFalse();
        assertThatThrownBy(() -> nfe.cancelar()).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> nfe.vincularFilho(cte)).isInstanceOf(RegraDeNegocioException.class);

        DocumentoFiscal mdfe2 = new DocumentoFiscal(dados(TipoDocumentoFiscal.MDFE, null), null);
        assertThat(mdfe2.encerrar()).isTrue();
        assertThat(mdfe2.getStatus()).isEqualTo(StatusDocumentoFiscal.ENCERRADO);
        assertThat(mdfe2.encerrar()).isFalse();
        assertThat(cte.encerrar()).isFalse();

        mdfe2.vincularEspelho(7L);
        assertThat(mdfe2.getIdEspelhoFiscal()).isEqualTo(7L);
        assertThat(cte.getIdFaturamento()).isNull();
        assertThatThrownBy(() -> cte.vincularFaturamento(null)).isInstanceOf(RegraDeNegocioException.class);
        cte.vincularFaturamento(9L);
        assertThat(cte.getIdFaturamento()).isEqualTo(9L);
        cte.vincularFaturamento(8L);
        assertThat(cte.getIdFaturamento()).isEqualTo(9L);
        assertThat(cte.snapshot()).containsEntry("id_faturamento", 9L);
        assertThat(nfe.snapshot()).containsKey("chave_acesso");
        assertThat(Reflexao.instanciarVazio(DocumentoFiscal.class)).isInstanceOf(DocumentoFiscal.class);
    }

    @Test
    void documentoFiscalValidacoes() {
        assertThatThrownBy(() -> new DocumentoFiscal(
                new DadosDocumento(TipoDocumentoFiscal.CTE, "1", 1_000_000_000, ChavesFiscais.proxima("57"), "P", AGORA,
                        AGORA, BigDecimal.ONE, 1L, 1L, 1L),
                null)).isInstanceOf(RegraDeNegocioException.class);

        String chave57 = ChavesFiscais.proxima("57");
        assertThatThrownBy(() -> new DocumentoFiscal(new DadosDocumento(TipoDocumentoFiscal.NFE, "1", 1, chave57, "P",
                AGORA, AGORA, BigDecimal.ONE, 1L, 1L, null), null)).isInstanceOf(RegraDeNegocioException.class);

        assertThatThrownBy(
                () -> new DocumentoFiscal(dados(TipoDocumentoFiscal.MDFE, 1L), null))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(
                () -> new DocumentoFiscal(dados(TipoDocumentoFiscal.CTE, null), null))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new DocumentoFiscal(
                new DadosDocumento(TipoDocumentoFiscal.CTE, "1", 1, ChavesFiscais.proxima("57"), "P", AGORA, AGORA,
                        BigDecimal.ONE, 1L, 1L, null),
                null)).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new DocumentoFiscal(
                new DadosDocumento(TipoDocumentoFiscal.CTE, "AB", 1, ChavesFiscais.proxima("57"), "P", AGORA, AGORA,
                        BigDecimal.ONE, 1L, 1L, 1L),
                null)).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new DocumentoFiscal(
                new DadosDocumento(TipoDocumentoFiscal.CTE, "1", 1, ChavesFiscais.proxima("57"),
                        "X".repeat(21), AGORA, AGORA, BigDecimal.ONE, 1L, 1L, 1L),
                null)).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void espelhoFiscalVersoesRetornoESubstituicao() {
        EspelhoFiscal espelho = new EspelhoFiscal(1L, 1L, "{}", 99L, AGORA);

        Reflexao.invocarGetters(espelho);
        assertThat(espelho.vigente()).isTrue();
        assertThat(espelho.snapshot()).containsEntry("versao", 1L);

        espelho.substituir();
        assertThat(espelho.getStatus()).isEqualTo(StatusEspelho.SUBSTITUIDO);
        assertThat(espelho.vigente()).isFalse();
        assertThatThrownBy(espelho::substituir).isInstanceOf(RegraDeNegocioException.class);

        EspelhoFiscal concluido = new EspelhoFiscal(1L, 2L, "{}", 99L, AGORA);
        Reflexao.definir(concluido, "status", StatusEspelho.CONCLUIDO);
        assertThatThrownBy(concluido::substituir).isInstanceOf(RegraDeNegocioException.class);

        EspelhoFiscal vigente = new EspelhoFiscal(1L, 3L, "{}", 99L, AGORA);
        EspelhoFiscal gerado = new EspelhoFiscal(1L, 5L, "{}", 99L, AGORA);
        gerado.aplicarRetorno(StatusEspelho.GERADO);
        assertThat(gerado.getStatus()).isEqualTo(StatusEspelho.GERADO);

        vigente.aplicarRetorno(StatusEspelho.RETORNO_PARCIAL);
        assertThat(vigente.getStatus()).isEqualTo(StatusEspelho.RETORNO_PARCIAL);
        vigente.aplicarRetorno(StatusEspelho.CONCLUIDO);
        assertThat(vigente.getStatus()).isEqualTo(StatusEspelho.CONCLUIDO);

        EspelhoFiscal cancelado = new EspelhoFiscal(1L, 4L, "{}", 99L, AGORA);
        Reflexao.definir(cancelado, "status", StatusEspelho.CANCELADO);
        cancelado.aplicarRetorno(StatusEspelho.CONCLUIDO);
        assertThat(cancelado.getStatus()).isEqualTo(StatusEspelho.CANCELADO);

        assertThatThrownBy(() -> vigente.aplicarRetorno(StatusEspelho.SUBSTITUIDO))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new EspelhoFiscal(1L, 0L, "{}", 1L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);

        EspelhoFiscal paraCancelar = new EspelhoFiscal(1L, 6L, "{}", 99L, AGORA);
        paraCancelar.cancelar();
        assertThat(paraCancelar.getStatus()).isEqualTo(StatusEspelho.CANCELADO);
        assertThatThrownBy(paraCancelar::cancelar).isInstanceOf(RegraDeNegocioException.class);
        EspelhoFiscal substituido = new EspelhoFiscal(1L, 7L, "{}", 99L, AGORA);
        substituido.substituir();
        assertThatThrownBy(substituido::cancelar).isInstanceOf(RegraDeNegocioException.class);

        vigente.anexarPdf(55L);
        assertThat(vigente.getIdArquivoPdf()).isEqualTo(55L);
        assertThat(Reflexao.instanciarVazio(EspelhoFiscal.class)).isInstanceOf(EspelhoFiscal.class);
    }

    @Test
    void ciotEValePedagio() {
        Ciot ciot = new Ciot(1L, "CIOT-123", new BigDecimal("1500.00"));
        ValePedagio vale = new ValePedagio(1L, "VP-9", new BigDecimal("89.90"));

        Reflexao.invocarGetters(ciot);
        Reflexao.invocarGetters(vale);
        assertThat(ciot.encerrar()).isTrue();
        assertThat(ciot.getStatus()).isEqualTo(StatusCiot.ENCERRADO);
        assertThat(ciot.encerrar()).isFalse();

        assertThatThrownBy(() -> new Ciot(1L, "X".repeat(21), BigDecimal.ONE))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new ValePedagio(1L, "Y".repeat(21), BigDecimal.ONE))
                .isInstanceOf(RegraDeNegocioException.class);

        assertThat(Reflexao.instanciarVazio(Ciot.class)).isInstanceOf(Ciot.class);
        assertThat(Reflexao.instanciarVazio(ValePedagio.class)).isInstanceOf(ValePedagio.class);
    }

    @Test
    void tiposFiscaisEEnumsDeDominio() {
        for (TipoDocumentoFiscal t : TipoDocumentoFiscal.values()) {
            assertThat(t.modelo()).hasSize(2);
            assertThat(t.rotulo()).isNotBlank();
        }
        assertThat(TipoDocumentoFiscal.CTE.exigeXml()).isTrue();
        assertThat(TipoDocumentoFiscal.NFE.exigeXml()).isFalse();

        assertThat(StatusFaturamento.values()).contains(StatusFaturamento.EMITIDO, StatusFaturamento.CANCELADO);
        assertThat(StatusLancamento.values()).isNotEmpty();
        assertThat(TipoLancamento.values()).contains(TipoLancamento.PAGAR, TipoLancamento.RECEBER);
        assertThat(StatusDocumentoFiscal.values()).isNotEmpty();
        assertThat(StatusEspelho.values()).isNotEmpty();
        assertThat(StatusCiot.values()).contains(StatusCiot.ATIVO, StatusCiot.ENCERRADO);
        assertThat(TipoCusto.values()).contains(TipoCusto.DIESEL);
        assertThat(ChecklistDoEspelho.ItemChecklist.values()).hasSize(7);
    }
}