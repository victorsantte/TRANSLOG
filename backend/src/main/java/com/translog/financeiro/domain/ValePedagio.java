package com.translog.financeiro.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.translog.comum.domain.Validacoes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Vale-pedágio da viagem (RF-24), registrado manualmente. */
@Entity
@Table(name = "vale_pedagio")
public class ValePedagio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_vale_pedagio")
    private Long id;

    @Column(name = "id_viagem", nullable = false, updatable = false)
    private Long idViagem;

    @Column(name = "numero", nullable = false, updatable = false)
    private String numero;

    @Column(name = "valor", nullable = false, updatable = false)
    private BigDecimal valor;

    protected ValePedagio() {
    }

    public ValePedagio(Long idViagem, String numero, BigDecimal valor) {
        this.idViagem = Validacoes.obrigatorio(idViagem, "Viagem");
        this.numero = Ciot.Numeros.numeroDeAte20(numero, "Número do vale-pedágio");
        this.valor = Validacoes.naoNegativo(valor, "Valor do vale-pedágio").setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public Long getIdViagem() {
        return idViagem;
    }

    public String getNumero() {
        return numero;
    }

    public BigDecimal getValor() {
        return valor;
    }
}
