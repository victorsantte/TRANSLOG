package com.translog.wms.domain;

import java.time.Instant;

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
 * Movimentação interna de um lote (RF-07). Reproduz os CHECKs do banco: origem obrigatória em TRANSFERENCIA e
 * EXPEDICAO (nula em RECEBIMENTO); destino obrigatório em TRANSFERENCIA e RECEBIMENTO (nulo em EXPEDICAO).
 */
@Entity
@Table(name = "movimentacao_interna")
public class MovimentacaoInterna {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_movimentacao")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoMovimentacao tipo;

    @Column(name = "data_movimentacao", nullable = false)
    private Instant dataMovimentacao;

    @Column(name = "observacao", nullable = false)
    private String observacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_lote", nullable = false)
    private LoteCarga lote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_posicao_origem")
    private PosicaoEstoque origem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_posicao_destino")
    private PosicaoEstoque destino;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_doca", nullable = false)
    private Doca doca;

    @Column(name = "id_usuario", nullable = false)
    private Long idUsuario;

    protected MovimentacaoInterna() {
    }

    MovimentacaoInterna(TipoMovimentacao tipo, LoteCarga lote, PosicaoEstoque origem, PosicaoEstoque destino,
            Doca doca, String observacao, Long idUsuario, Instant agora) {
        boolean precisaOrigem = tipo != TipoMovimentacao.RECEBIMENTO;
        boolean precisaDestino = tipo != TipoMovimentacao.EXPEDICAO;
        if (precisaOrigem != (origem != null) || precisaDestino != (destino != null)) {
            throw new RegraDeNegocioException("Posições de origem e destino incompatíveis com " + tipo);
        }
        this.tipo = tipo;
        this.lote = lote;
        this.origem = origem;
        this.destino = destino;
        this.doca = Validacoes.obrigatorio(doca, "Doca");
        this.observacao = observacao == null || observacao.isBlank() ? "Sem observação" : observacao.trim();
        this.idUsuario = Validacoes.obrigatorio(idUsuario, "Usuário");
        this.dataMovimentacao = agora;
    }

    public Long getId() {
        return id;
    }

    public TipoMovimentacao getTipo() {
        return tipo;
    }

    public Instant getDataMovimentacao() {
        return dataMovimentacao;
    }

    public String getObservacao() {
        return observacao;
    }

    public LoteCarga getLote() {
        return lote;
    }

    public PosicaoEstoque getOrigem() {
        return origem;
    }

    public PosicaoEstoque getDestino() {
        return destino;
    }

    public Doca getDoca() {
        return doca;
    }

    public Long getIdUsuario() {
        return idUsuario;
    }
}
