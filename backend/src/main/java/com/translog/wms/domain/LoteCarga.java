package com.translog.wms.domain;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.Validacoes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Lote físico de um pedido no CD (RF-07). Respeita o CHECK do banco: ARMAZENADO e EM_SEPARACAO têm posição
 * atual; RECEBIDO e EXPEDIDO não têm.
 */
@Entity
@Table(name = "lote_carga")
public class LoteCarga {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_lote")
    private Long id;

    @Column(name = "codigo_lote", nullable = false, updatable = false)
    private String codigoLote;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusLote status = StatusLote.RECEBIDO;

    @Column(name = "data_recebimento", nullable = false, updatable = false)
    private Instant dataRecebimento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_pedido", nullable = false, updatable = false)
    private PedidoTransporte pedido;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_posicao_atual")
    private PosicaoEstoque posicaoAtual;

    protected LoteCarga() {
    }

    /** O pedido precisa estar aguardando consolidação ou consolidado (não cancelado, em rota ou finalizado). */
    public LoteCarga(String codigoLote, PedidoTransporte pedido, Instant agora) {
        this.codigoLote = Validacoes.texto(codigoLote, "Código do lote");
        this.pedido = Validacoes.obrigatorio(pedido, "Pedido");
        if (!pedido.getStatus().antesDeEmRota()) {
            throw new RegraDeNegocioException("O pedido " + pedido.getNumeroPedido() + " está "
                    + pedido.getStatus() + " e não recebe lotes");
        }
        this.dataRecebimento = agora;
    }

    /**
     * Pedido que saiu em viagem sem lote no CD e sofreu avaria: o lote nasce EXPEDIDO para sustentar o registro da
     * avaria (premissa da Etapa 6).
     */
    public static LoteCarga expedidoEmRota(String codigoLote, PedidoTransporte pedido, Instant agora) {
        if (pedido.getStatus() != StatusPedido.EM_ROTA) {
            throw new RegraDeNegocioException("O pedido " + pedido.getNumeroPedido() + " está " + pedido.getStatus()
                    + " e não está em rota");
        }
        LoteCarga lote = new LoteCarga();
        lote.codigoLote = Validacoes.texto(codigoLote, "Código do lote");
        lote.pedido = pedido;
        lote.status = StatusLote.EXPEDIDO;
        lote.dataRecebimento = agora;
        return lote;
    }

    /** RECEBIMENTO: o lote recebido na doca é guardado na posição de destino. */
    public MovimentacaoInterna armazenar(PosicaoEstoque destino, Doca doca, String observacao, Long idUsuario,
            Instant agora) {
        exigirStatus("armazenado", StatusLote.RECEBIDO);
        exigirMesmoCentro(doca, destino);
        destino.ocupar(pedido.getPesoTotalKg());
        this.posicaoAtual = destino;
        this.status = StatusLote.ARMAZENADO;
        return new MovimentacaoInterna(TipoMovimentacao.RECEBIMENTO, this, null, destino, doca, observacao,
                idUsuario, agora);
    }

    /** TRANSFERENCIA: troca a posição de um lote armazenado; a posição antiga é liberada. */
    public MovimentacaoInterna transferir(PosicaoEstoque destino, Doca doca, String observacao, Long idUsuario,
            Instant agora) {
        exigirStatus("transferido", StatusLote.ARMAZENADO);
        exigirMesmoCentro(doca, destino);
        PosicaoEstoque origem = posicaoAtual;
        destino.ocupar(pedido.getPesoTotalKg());
        origem.liberar();
        this.posicaoAtual = destino;
        return new MovimentacaoInterna(TipoMovimentacao.TRANSFERENCIA, this, origem, destino, doca, observacao,
                idUsuario, agora);
    }

    public void iniciarSeparacao() {
        exigirStatus("separado", StatusLote.ARMAZENADO);
        this.status = StatusLote.EM_SEPARACAO;
    }

    /** EXPEDICAO: o lote sai da posição atual e deixa o CD. */
    public MovimentacaoInterna expedir(Doca doca, String observacao, Long idUsuario, Instant agora) {
        exigirStatus("expedido", StatusLote.ARMAZENADO, StatusLote.EM_SEPARACAO);
        exigirMesmoCentro(doca, posicaoAtual);
        PosicaoEstoque origem = posicaoAtual;
        origem.liberar();
        this.posicaoAtual = null;
        this.status = StatusLote.EXPEDIDO;
        return new MovimentacaoInterna(TipoMovimentacao.EXPEDICAO, this, origem, null, doca, observacao, idUsuario,
                agora);
    }

    private void exigirStatus(String acao, StatusLote... permitidos) {
        for (StatusLote permitido : permitidos) {
            if (status == permitido) {
                return;
            }
        }
        throw new RegraDeNegocioException("O lote " + codigoLote + " está " + status + " e não pode ser " + acao);
    }

    private void exigirMesmoCentro(Doca doca, PosicaoEstoque posicao) {
        doca.exigirUtilizavel();
        Long centroDoca = doca.getCentro().getId();
        if (!Objects.equals(centroDoca, posicao.getCentro().getId())
                || !Objects.equals(centroDoca, pedido.getIdCd())) {
            throw new RegraDeNegocioException(
                    "Doca, posição e pedido do lote devem pertencer ao mesmo centro de distribuição");
        }
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_lote", id);
        retrato.put("codigo_lote", codigoLote);
        retrato.put("status", status.name());
        retrato.put("id_pedido", pedido.getId());
        retrato.put("id_posicao_atual", posicaoAtual == null ? null : posicaoAtual.getId());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getCodigoLote() {
        return codigoLote;
    }

    public StatusLote getStatus() {
        return status;
    }

    public Instant getDataRecebimento() {
        return dataRecebimento;
    }

    public PedidoTransporte getPedido() {
        return pedido;
    }

    public PosicaoEstoque getPosicaoAtual() {
        return posicaoAtual;
    }
}
