package com.translog.frota.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.translog.comum.domain.RegraDeNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "apolice_seguro")
public class ApoliceSeguro {

    public record DadosApolice(String seguradora, String numeroApolice, LocalDate dataInicio,
            LocalDate dataVencimento, BigDecimal valorCobertura) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_apolice")
    private Long id;

    @Column(name = "seguradora", nullable = false)
    private String seguradora;

    @Column(name = "numero_apolice", nullable = false)
    private String numeroApolice;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "data_vencimento", nullable = false)
    private LocalDate dataVencimento;

    @Column(name = "valor_cobertura", nullable = false)
    private BigDecimal valorCobertura;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_veiculo")
    private Veiculo veiculo;

    protected ApoliceSeguro() {
    }

    ApoliceSeguro(Veiculo veiculo, DadosApolice dados) {
        if (dados.dataVencimento().isBefore(dados.dataInicio())) {
            throw new RegraDeNegocioException("O vencimento da apólice não pode ser anterior ao início");
        }
        if (dados.valorCobertura().signum() <= 0) {
            throw new RegraDeNegocioException("O valor de cobertura deve ser maior que zero");
        }
        this.veiculo = veiculo;
        this.seguradora = dados.seguradora();
        this.numeroApolice = dados.numeroApolice();
        this.dataInicio = dados.dataInicio();
        this.dataVencimento = dados.dataVencimento();
        this.valorCobertura = dados.valorCobertura();
    }

    public Long getId() {
        return id;
    }

    public String getSeguradora() {
        return seguradora;
    }

    public String getNumeroApolice() {
        return numeroApolice;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public LocalDate getDataVencimento() {
        return dataVencimento;
    }

    public BigDecimal getValorCobertura() {
        return valorCobertura;
    }
}
