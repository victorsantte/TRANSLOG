package com.translog.financeiro.domain;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Um item por pedido faturado. */
@Entity
@Table(name = "item_faturamento")
public class ItemFaturamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_item_faturamento")
    private Long id;

    @Column(name = "descricao", nullable = false, updatable = false)
    private String descricao;

    @Column(name = "valor_frete", nullable = false, updatable = false)
    private BigDecimal valorFrete;

    @Column(name = "id_pedido", nullable = false, updatable = false)
    private Long idPedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_faturamento", nullable = false, updatable = false)
    private Faturamento faturamento;

    protected ItemFaturamento() {
    }

    ItemFaturamento(Faturamento faturamento, Long idPedido, String descricao, BigDecimal valorFrete) {
        this.faturamento = faturamento;
        this.idPedido = idPedido;
        this.descricao = descricao;
        this.valorFrete = valorFrete;
    }

    public Long getId() {
        return id;
    }

    public String getDescricao() {
        return descricao;
    }

    public BigDecimal getValorFrete() {
        return valorFrete;
    }

    public Long getIdPedido() {
        return idPedido;
    }

    public Faturamento getFaturamento() {
        return faturamento;
    }
}
