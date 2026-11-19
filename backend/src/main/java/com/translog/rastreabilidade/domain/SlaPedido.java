package com.translog.rastreabilidade.domain;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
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

/** Acompanhamento do SLA de um pedido (RN-15): um registro por pedido, criado quando ele entra em viagem. */
@Entity
@Table(name = "sla_acompanhamento")
public class SlaPedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sla")
    private Long id;

    @Column(name = "prazo_limite", nullable = false, updatable = false)
    private Instant prazoLimite;

    @Column(name = "tempo_restante_pct")
    private BigDecimal tempoRestantePct;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusSla status;

    @Column(name = "data_entrega_real")
    private Instant dataEntregaReal;

    @Column(name = "entregue_no_prazo", nullable = false)
    private boolean entregueNoPrazo;

    @Column(name = "data_atualizacao", nullable = false)
    private Instant dataAtualizacao;

    @Column(name = "id_pedido", nullable = false, updatable = false)
    private Long idPedido;

    @Column(name = "id_contrato", nullable = false, updatable = false)
    private Long idContrato;

    protected SlaPedido() {
    }

    private SlaPedido(Long idPedido, Long idContrato, Instant inicio, int prazoHoras) {
        this.idPedido = Validacoes.obrigatorio(idPedido, "Pedido");
        this.idContrato = Validacoes.obrigatorio(idContrato, "Contrato");
        this.prazoLimite = Validacoes.obrigatorio(inicio, "Início do SLA").plus(prazoDe(prazoHoras));
    }

    /** O relógio começa em {@code inicio}; o prazo limite é o início somado ao prazo do contrato. */
    public static SlaPedido iniciar(Long idPedido, Long idContrato, Instant inicio, int prazoHoras,
            BigDecimal percentualAlerta, Instant agora) {
        SlaPedido sla = new SlaPedido(idPedido, idContrato, inicio, prazoHoras);
        sla.status = StatusSla.NO_PRAZO;
        sla.recalcular(agora, prazoHoras, percentualAlerta);
        return sla;
    }

    private static Duration prazoDe(int prazoHoras) {
        return Duration.ofHours(Validacoes.inteiroPositivo(prazoHoras, "Prazo do SLA"));
    }

    /**
     * Recalcula o tempo restante e o status; devolve {@code true} quando a carga acaba de entrar em EM_RISCO ou em
     * VIOLADO (momento do alerta da RN-15). SLA concluído não muda.
     */
    public boolean recalcular(Instant agora, int prazoHoras, BigDecimal percentualAlerta) {
        if (status == StatusSla.CONCLUIDO) {
            return false;
        }
        StatusSla anterior = status;
        this.tempoRestantePct = CalculadoraDeSla.percentualRestante(agora, prazoLimite, prazoDe(prazoHoras));
        this.status = CalculadoraDeSla.avaliar(agora, prazoLimite, tempoRestantePct, percentualAlerta);
        this.dataAtualizacao = agora;
        return status != anterior && status != StatusSla.NO_PRAZO;
    }

    /**
     * Encerra o acompanhamento quando a carga tem desfecho. {@code entregue} indica ENTREGUE; avaria e devolução
     * também encerram, mas nunca contam como entregues no prazo.
     */
    public void concluir(Instant dataEntrega, boolean entregue) {
        if (status == StatusSla.CONCLUIDO) {
            throw new RegraDeNegocioException("O SLA do pedido já está concluído");
        }
        this.status = StatusSla.CONCLUIDO;
        this.dataEntregaReal = Validacoes.obrigatorio(dataEntrega, "Data da entrega");
        this.entregueNoPrazo = entregue && CalculadoraDeSla.noPrazo(dataEntrega, prazoLimite);
        this.tempoRestantePct = null;
        this.dataAtualizacao = dataEntrega;
    }

    /** Concluído depois do prazo limite (vale também para avaria e devolução); base da multa de SLA (RN-13). */
    public boolean atrasada() {
        return status == StatusSla.CONCLUIDO && !CalculadoraDeSla.noPrazo(dataEntregaReal, prazoLimite);
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_sla", id);
        retrato.put("id_pedido", idPedido);
        retrato.put("status", status.name());
        retrato.put("prazo_limite", prazoLimite.toString());
        retrato.put("entregue_no_prazo", entregueNoPrazo);
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public Instant getPrazoLimite() {
        return prazoLimite;
    }

    public BigDecimal getTempoRestantePct() {
        return tempoRestantePct;
    }

    public StatusSla getStatus() {
        return status;
    }

    public Instant getDataEntregaReal() {
        return dataEntregaReal;
    }

    public boolean isEntregueNoPrazo() {
        return entregueNoPrazo;
    }

    public Instant getDataAtualizacao() {
        return dataAtualizacao;
    }

    public Long getIdPedido() {
        return idPedido;
    }

    public Long getIdContrato() {
        return idContrato;
    }
}
