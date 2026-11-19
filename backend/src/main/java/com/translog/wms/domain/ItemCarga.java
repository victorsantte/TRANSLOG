package com.translog.wms.domain;

import java.math.BigDecimal;

import com.translog.comum.domain.Validacoes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Item do pedido. Peso e volume são os totais da linha (já consideram a quantidade). */
@Entity
@Table(name = "item_carga")
public class ItemCarga {

    public record DadosItem(String descricao, Integer quantidade, BigDecimal pesoKg, BigDecimal volumeM3,
            BigDecimal valorDeclarado) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_item")
    private Long id;

    @Column(name = "descricao", nullable = false)
    private String descricao;

    @Column(name = "quantidade", nullable = false)
    private int quantidade;

    @Column(name = "peso_kg", nullable = false)
    private BigDecimal pesoKg;

    @Column(name = "volume_m3", nullable = false)
    private BigDecimal volumeM3;

    @Column(name = "valor_declarado", nullable = false)
    private BigDecimal valorDeclarado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_pedido", nullable = false)
    private PedidoTransporte pedido;

    protected ItemCarga() {
    }

    ItemCarga(PedidoTransporte pedido, DadosItem d) {
        this.pedido = pedido;
        this.descricao = Validacoes.texto(d.descricao(), "Descrição do item");
        this.quantidade = Validacoes.inteiroPositivo(d.quantidade(), "Quantidade do item");
        this.pesoKg = Validacoes.positivo(d.pesoKg(), "Peso do item");
        this.volumeM3 = Validacoes.positivo(d.volumeM3(), "Volume do item");
        this.valorDeclarado = Validacoes.naoNegativo(d.valorDeclarado(), "Valor declarado do item");
    }

    public Long getId() {
        return id;
    }

    public String getDescricao() {
        return descricao;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public BigDecimal getPesoKg() {
        return pesoKg;
    }

    public BigDecimal getVolumeM3() {
        return volumeM3;
    }

    public BigDecimal getValorDeclarado() {
        return valorDeclarado;
    }
}
