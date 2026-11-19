package com.translog.notificacoes.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.translog.comum.domain.Validacoes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "indicador_kpi")
public class IndicadorKpi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_indicador")
    private Long id;

    @Column(name = "codigo", nullable = false, updatable = false)
    private String codigo;

    @Column(name = "valor", nullable = false, updatable = false)
    private BigDecimal valor;

    @Column(name = "periodo_inicio", nullable = false, updatable = false)
    private LocalDate periodoInicio;

    @Column(name = "periodo_fim", nullable = false, updatable = false)
    private LocalDate periodoFim;

    @Column(name = "data_calculo", nullable = false, updatable = false)
    private Instant dataCalculo;

    protected IndicadorKpi() {
    }

    public IndicadorKpi(String codigo, BigDecimal valor, LocalDate inicio, LocalDate fim, Instant agora) {
        this.codigo = Validacoes.texto(codigo, "Código do indicador");
        this.valor = Validacoes.obrigatorio(valor, "Valor do indicador");
        this.periodoInicio = Validacoes.obrigatorio(inicio, "Início do período");
        this.periodoFim = Validacoes.obrigatorio(fim, "Fim do período");
        if (periodoFim.isBefore(periodoInicio)) {
            throw new com.translog.comum.domain.RegraDeNegocioException("Período do indicador inválido");
        }
        this.dataCalculo = agora;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getPeriodoInicio() {
        return periodoInicio;
    }

    public LocalDate getPeriodoFim() {
        return periodoFim;
    }

    public Instant getDataCalculo() {
        return dataCalculo;
    }
}
