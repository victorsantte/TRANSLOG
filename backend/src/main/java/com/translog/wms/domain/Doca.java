package com.translog.wms.domain;

import java.util.LinkedHashMap;
import java.util.Map;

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

/** Doca de recebimento e/ou expedição de um centro de distribuição (RF-07). */
@Entity
@Table(name = "doca")
public class Doca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_doca")
    private Long id;

    @Column(name = "codigo", nullable = false)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoDoca tipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusDoca status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cd", nullable = false)
    private CentroDistribuicao centro;

    protected Doca() {
    }

    public Doca(CentroDistribuicao centro, String codigo, TipoDoca tipo) {
        this.centro = Validacoes.obrigatorio(centro, "Centro de distribuição");
        atualizar(codigo, tipo, StatusDoca.LIVRE);
    }

    public void atualizar(String codigo, TipoDoca tipo, StatusDoca status) {
        this.codigo = Validacoes.texto(codigo, "Código da doca");
        this.tipo = Validacoes.obrigatorio(tipo, "Tipo da doca");
        this.status = Validacoes.obrigatorio(status, "Status da doca");
    }

    public void exigirUtilizavel() {
        if (status == StatusDoca.INTERDITADA) {
            throw new RegraDeNegocioException("A doca " + codigo + " está interditada");
        }
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_doca", id);
        retrato.put("codigo", codigo);
        retrato.put("tipo", tipo.name());
        retrato.put("status", status.name());
        retrato.put("id_cd", centro.getId());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public TipoDoca getTipo() {
        return tipo;
    }

    public StatusDoca getStatus() {
        return status;
    }

    public CentroDistribuicao getCentro() {
        return centro;
    }
}
