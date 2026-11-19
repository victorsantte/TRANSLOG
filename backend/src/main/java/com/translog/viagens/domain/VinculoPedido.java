package com.translog.viagens.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Vínculo entre a viagem e um pedido consolidado (tabela viagem_pedido); inativo quando o pedido sai da viagem. */
@Entity
@Table(name = "viagem_pedido")
public class VinculoPedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_viagem_pedido")
    private Long id;

    @Column(name = "data_vinculo", nullable = false, updatable = false)
    private Instant dataVinculo;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_viagem", nullable = false, updatable = false)
    private Viagem viagem;

    @Column(name = "id_pedido", nullable = false, updatable = false)
    private Long idPedido;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_parada_entrega")
    private ParadaViagem paradaEntrega;

    protected VinculoPedido() {
    }

    VinculoPedido(Viagem viagem, Long idPedido, Instant dataVinculo) {
        this.viagem = viagem;
        this.idPedido = idPedido;
        this.dataVinculo = dataVinculo;
    }

    void vincularParada(ParadaViagem parada) {
        this.paradaEntrega = parada;
    }

    void desativar() {
        this.ativo = false;
        this.paradaEntrega = null;
    }

    public Long getId() {
        return id;
    }

    public Instant getDataVinculo() {
        return dataVinculo;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public Viagem getViagem() {
        return viagem;
    }

    public Long getIdPedido() {
        return idPedido;
    }

    public ParadaViagem getParadaEntrega() {
        return paradaEntrega;
    }
}
