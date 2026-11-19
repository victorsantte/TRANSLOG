package com.translog.financeiro.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.translog.financeiro.domain.ChecklistDoEspelho.Pendencia;
import com.translog.financeiro.domain.StatusCiot;
import com.translog.financeiro.domain.StatusDocumentoFiscal;
import com.translog.financeiro.domain.StatusEspelho;
import com.translog.financeiro.domain.StatusFaturamento;
import com.translog.financeiro.domain.StatusLancamento;
import com.translog.financeiro.domain.TipoCusto;
import com.translog.financeiro.domain.TipoDocumentoFiscal;
import com.translog.financeiro.domain.TipoLancamento;

/** Visões de leitura do contexto financeiro. */
public final class FinanceiroViews {

    public record CustoView(Long id, TipoCusto tipo, String descricao, BigDecimal consumoDieselLitros,
            BigDecimal valorEstimado, BigDecimal valorRealizado, Instant dataLancamento) {
    }

    public record CustosDaViagem(UUID viagemId, List<CustoView> custos, BigDecimal totalEstimado,
            BigDecimal totalRealizado) {
    }

    public record ItemFaturamentoView(Long idPedido, String descricao, BigDecimal valorFrete) {
    }

    public record FaturamentoView(UUID id, String numero, StatusFaturamento status, UUID viagemId,
            String codigoViagem, Long idCliente, BigDecimal valorFrete, BigDecimal valorMultaSla,
            BigDecimal valorTotal, Instant dataEmissao, List<ItemFaturamentoView> itens) {
    }

    public record SemFaturamento(Long idCliente, String motivo) {
    }

    public record ResultadoFaturamento(List<FaturamentoView> gerados, List<SemFaturamento> semFaturamento) {
    }

    public record LancamentoView(Long id, TipoLancamento tipo, String descricao, BigDecimal valor,
            LocalDate dataVencimento, LocalDate dataLiquidacao, StatusLancamento status, UUID faturamentoId,
            Long custoId) {
    }

    public record ResultadoRotinaLancamentos(int marcadosComoAtrasados) {
    }

    public record CiotView(Long id, UUID viagemId, String numero, BigDecimal valor, StatusCiot status) {
    }

    public record ValePedagioView(Long id, UUID viagemId, String numero, BigDecimal valor) {
    }

    public record DocumentoFiscalView(UUID id, TipoDocumentoFiscal tipo, String modelo, String serie, int numero,
            String chaveAcesso, StatusDocumentoFiscal status, String protocoloAutorizacao, Instant dataEmissao,
            Instant dataAutorizacao, BigDecimal valorTotal, UUID viagemId, UUID pedidoId, boolean xmlRegistrado,
            List<UUID> vinculados) {
    }

    public record EspelhoResumo(UUID id, UUID viagemId, long versao, StatusEspelho status, Instant dataGeracao) {
    }

    public record EspelhoView(UUID id, UUID viagemId, long versao, StatusEspelho status, Instant dataGeracao,
            EspelhoDados dados, List<Pendencia> pendenciasAtuais) {
    }

    /** Conteúdo gravado em JSON no espelho fiscal. */
    public record EspelhoDados(String viagem, String placaVeiculo, String motorista, BigDecimal distanciaPrevistaKm,
            String geradoEm, CiotDados ciot, List<ValeDados> valesPedagio, List<PedidoDados> pedidos,
            List<Pendencia> pendencias) {
    }

    public record CiotDados(String numero, BigDecimal valor) {
    }

    public record ValeDados(String numero, BigDecimal valor) {
    }

    public record ParteDados(String papel, String documento, String nome, String cidade, String uf, String cep) {
    }

    public record PedidoDados(String numero, List<ParteDados> partes, BigDecimal pesoKg,
            BigDecimal valorMercadoria, BigDecimal distanciaKm, BigDecimal valorFrete) {
    }

    private FinanceiroViews() {
    }
}
