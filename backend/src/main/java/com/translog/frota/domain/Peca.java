package com.translog.frota.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.hibernate.annotations.UpdateTimestamp;

import com.translog.comum.domain.RegraDeNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Peça ou pneu em estoque (RF-15). O estoque nunca fica negativo. */
@Entity
@Table(name = "peca")
public class Peca {

    public record DadosPeca(String codigo, String descricao, CategoriaPeca categoria, int quantidadeEstoque,
            int estoqueMinimo, BigDecimal custoUnitario) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_peca")
    private Long id;

    @Column(name = "codigo", nullable = false)
    private String codigo;

    @Column(name = "descricao", nullable = false)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(name = "categoria", nullable = false)
    private CategoriaPeca categoria;

    @Column(name = "quantidade_estoque", nullable = false)
    private int quantidadeEstoque;

    @Column(name = "estoque_minimo", nullable = false)
    private int estoqueMinimo;

    @Column(name = "custo_unitario", nullable = false)
    private BigDecimal custoUnitario;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected Peca() {
    }

    public Peca(DadosPeca dados) {
        aplicar(dados);
    }

    public void atualizar(DadosPeca dados) {
        aplicar(dados);
    }

    private void aplicar(DadosPeca d) {
        if (d.quantidadeEstoque() < 0 || d.estoqueMinimo() < 0) {
            throw new RegraDeNegocioException("Estoque e estoque mínimo não podem ser negativos");
        }
        if (d.custoUnitario().signum() < 0) {
            throw new RegraDeNegocioException("O custo unitário não pode ser negativo");
        }
        this.codigo = d.codigo();
        this.descricao = d.descricao();
        this.categoria = d.categoria();
        this.quantidadeEstoque = d.quantidadeEstoque();
        this.estoqueMinimo = d.estoqueMinimo();
        this.custoUnitario = d.custoUnitario();
    }

    /** Baixa de estoque: nunca deixa o saldo negativo. */
    public void baixar(int quantidade) {
        if (quantidade <= 0) {
            throw new RegraDeNegocioException("A quantidade da baixa deve ser maior que zero");
        }
        if (quantidade > quantidadeEstoque) {
            throw new RegraDeNegocioException("Estoque insuficiente da peça %s: disponível %d, solicitado %d"
                    .formatted(codigo, quantidadeEstoque, quantidade));
        }
        this.quantidadeEstoque -= quantidade;
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_peca", id);
        retrato.put("codigo", codigo);
        retrato.put("descricao", descricao);
        retrato.put("categoria", categoria.name());
        retrato.put("quantidade_estoque", quantidadeEstoque);
        retrato.put("estoque_minimo", estoqueMinimo);
        retrato.put("custo_unitario", custoUnitario);
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getDescricao() {
        return descricao;
    }

    public CategoriaPeca getCategoria() {
        return categoria;
    }

    public int getQuantidadeEstoque() {
        return quantidadeEstoque;
    }

    public int getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public BigDecimal getCustoUnitario() {
        return custoUnitario;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public long getVersion() {
        return version;
    }
}
