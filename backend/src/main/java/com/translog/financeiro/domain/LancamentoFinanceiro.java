package com.translog.financeiro.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.Validacoes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Lançamento a pagar (nasce de um custo) ou a receber (nasce de um faturamento), conforme D2. O sistema só registra
 * e concilia: liquidar é informar que o dinheiro já foi pago ou recebido fora dele.
 */
@Entity
@Table(name = "lancamento_financeiro")
public class LancamentoFinanceiro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_lancamento")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, updatable = false)
    private TipoLancamento tipo;

    @Column(name = "descricao", nullable = false, updatable = false)
    private String descricao;

    @Column(name = "valor", nullable = false, updatable = false)
    private BigDecimal valor;

    @Column(name = "data_vencimento", nullable = false, updatable = false)
    private LocalDate dataVencimento;

    @Column(name = "data_liquidacao")
    private LocalDate dataLiquidacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusLancamento status = StatusLancamento.PENDENTE;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private Instant dataCriacao;

    @Column(name = "id_faturamento", updatable = false)
    private Long idFaturamento;

    @Column(name = "id_custo", updatable = false)
    private Long idCusto;

    protected LancamentoFinanceiro() {
    }

    private LancamentoFinanceiro(TipoLancamento tipo, String descricao, BigDecimal valor, LocalDate vencimento,
            Instant agora) {
        this.tipo = tipo;
        this.descricao = Validacoes.texto(descricao, "Descrição do lançamento");
        this.valor = Validacoes.naoNegativo(valor, "Valor do lançamento");
        this.dataVencimento = Validacoes.obrigatorio(vencimento, "Data de vencimento");
        this.dataCriacao = agora;
    }

    public static LancamentoFinanceiro receber(String descricao, BigDecimal valor, LocalDate vencimento,
            Long idFaturamento, Instant agora) {
        LancamentoFinanceiro l = new LancamentoFinanceiro(TipoLancamento.RECEBER, descricao, valor, vencimento, agora);
        l.idFaturamento = Validacoes.obrigatorio(idFaturamento, "Faturamento");
        return l;
    }

    public static LancamentoFinanceiro pagar(String descricao, BigDecimal valor, LocalDate vencimento,
            Long idCusto, Instant agora) {
        LancamentoFinanceiro l = new LancamentoFinanceiro(TipoLancamento.PAGAR, descricao, valor, vencimento, agora);
        l.idCusto = Validacoes.obrigatorio(idCusto, "Custo");
        return l;
    }

    public boolean liquidado() {
        return status == StatusLancamento.PAGO || status == StatusLancamento.RECEBIDO;
    }

    /** PENDENTE ou ATRASADO passa a PAGO (a pagar) ou RECEBIDO (a receber). */
    public void liquidar(LocalDate data) {
        if (liquidado()) {
            throw new RegraDeNegocioException("O lançamento já está " + status);
        }
        this.dataLiquidacao = Validacoes.obrigatorio(data, "Data de liquidação");
        this.status = tipo == TipoLancamento.PAGAR ? StatusLancamento.PAGO : StatusLancamento.RECEBIDO;
    }

    /** PENDENTE vencido (vencimento anterior a hoje) passa a ATRASADO; devolve se mudou. */
    public boolean atualizarAtraso(LocalDate hoje) {
        if (status == StatusLancamento.PENDENTE && dataVencimento.isBefore(hoje)) {
            this.status = StatusLancamento.ATRASADO;
            return true;
        }
        return false;
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_lancamento", id);
        retrato.put("tipo", tipo.name());
        retrato.put("status", status.name());
        retrato.put("valor", valor);
        retrato.put("id_faturamento", idFaturamento);
        retrato.put("id_custo", idCusto);
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public TipoLancamento getTipo() {
        return tipo;
    }

    public String getDescricao() {
        return descricao;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getDataVencimento() {
        return dataVencimento;
    }

    public LocalDate getDataLiquidacao() {
        return dataLiquidacao;
    }

    public StatusLancamento getStatus() {
        return status;
    }

    public Instant getDataCriacao() {
        return dataCriacao;
    }

    public Long getIdFaturamento() {
        return idFaturamento;
    }

    public Long getIdCusto() {
        return idCusto;
    }
}
