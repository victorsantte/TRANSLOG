package com.translog.financeiro.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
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

/** Custo da viagem (RF-20): valor estimado na criação e valor realizado informado depois, uma única vez. */
@Entity
@Table(name = "custo_viagem")
public class CustoViagem {

    private static final int TAMANHO_DESCRICAO = 150;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_custo")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, updatable = false)
    private TipoCusto tipo;

    @Column(name = "descricao", nullable = false, updatable = false)
    private String descricao;

    @Column(name = "consumo_diesel_litros", updatable = false)
    private BigDecimal consumoDieselLitros;

    @Column(name = "valor_estimado", nullable = false, updatable = false)
    private BigDecimal valorEstimado;

    @Column(name = "valor_realizado")
    private BigDecimal valorRealizado;

    @Column(name = "data_lancamento", nullable = false, updatable = false)
    private Instant dataLancamento;

    @Column(name = "id_viagem", nullable = false, updatable = false)
    private Long idViagem;

    protected CustoViagem() {
    }

    public CustoViagem(Long idViagem, TipoCusto tipo, String descricao, BigDecimal consumoDieselLitros,
            BigDecimal valorEstimado, Instant agora) {
        this.idViagem = Validacoes.obrigatorio(idViagem, "Viagem");
        this.tipo = Validacoes.obrigatorio(tipo, "Tipo do custo");
        this.descricao = Validacoes.texto(descricao, "Descrição do custo");
        if (this.descricao.length() > TAMANHO_DESCRICAO) {
            throw new RegraDeNegocioException("Descrição do custo excede " + TAMANHO_DESCRICAO + " caracteres");
        }
        if (consumoDieselLitros != null && tipo != TipoCusto.DIESEL) {
            throw new RegraDeNegocioException("O consumo de diesel só se aplica ao custo do tipo DIESEL");
        }
        this.consumoDieselLitros = consumoDieselLitros == null ? null
                : Validacoes.naoNegativo(consumoDieselLitros, "Consumo de diesel").setScale(2, RoundingMode.HALF_UP);
        this.valorEstimado = Validacoes.naoNegativo(valorEstimado, "Valor estimado").setScale(2, RoundingMode.HALF_UP);
        this.dataLancamento = agora;
    }

    /** O valor realizado é informado uma vez: ele dá origem ao lançamento a pagar. */
    public void registrarRealizado(BigDecimal valor) {
        if (valorRealizado != null) {
            throw new RegraDeNegocioException("O valor realizado do custo já foi registrado");
        }
        this.valorRealizado = Validacoes.naoNegativo(valor, "Valor realizado").setScale(2, RoundingMode.HALF_UP);
    }

    public boolean realizado() {
        return valorRealizado != null;
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_custo", id);
        retrato.put("tipo", tipo.name());
        retrato.put("id_viagem", idViagem);
        retrato.put("valor_estimado", valorEstimado);
        retrato.put("valor_realizado", valorRealizado);
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public TipoCusto getTipo() {
        return tipo;
    }

    public String getDescricao() {
        return descricao;
    }

    public BigDecimal getConsumoDieselLitros() {
        return consumoDieselLitros;
    }

    public BigDecimal getValorEstimado() {
        return valorEstimado;
    }

    public BigDecimal getValorRealizado() {
        return valorRealizado;
    }

    public Instant getDataLancamento() {
        return dataLancamento;
    }

    public Long getIdViagem() {
        return idViagem;
    }
}
