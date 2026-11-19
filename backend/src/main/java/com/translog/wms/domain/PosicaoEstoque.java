package com.translog.wms.domain;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import com.translog.comum.domain.RegraDeNegocioException;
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

/** Posição de estoque (corredor, prateleira, nível); guarda no máximo um lote por vez (RF-07). */
@Entity
@Table(name = "posicao_estoque")
public class PosicaoEstoque {

    public record DadosPosicao(String codigo, String corredor, String prateleira, Integer nivel,
            BigDecimal capacidadeMaxKg) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_posicao")
    private Long id;

    @Column(name = "codigo", nullable = false)
    private String codigo;

    @Column(name = "corredor", nullable = false)
    private String corredor;

    @Column(name = "prateleira", nullable = false)
    private String prateleira;

    @Column(name = "nivel", nullable = false)
    private int nivel;

    @Column(name = "capacidade_max_kg", nullable = false)
    private BigDecimal capacidadeMaxKg;

    @Column(name = "ocupada", nullable = false)
    private boolean ocupada;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cd", nullable = false)
    private CentroDistribuicao centro;

    protected PosicaoEstoque() {
    }

    public PosicaoEstoque(CentroDistribuicao centro, DadosPosicao dados) {
        this.centro = Validacoes.obrigatorio(centro, "Centro de distribuição");
        atualizar(dados);
    }

    public void atualizar(DadosPosicao d) {
        this.codigo = Validacoes.texto(d.codigo(), "Código da posição");
        this.corredor = Validacoes.texto(d.corredor(), "Corredor");
        this.prateleira = Validacoes.texto(d.prateleira(), "Prateleira");
        this.nivel = Validacoes.inteiroPositivo(d.nivel(), "Nível");
        this.capacidadeMaxKg = Validacoes.positivo(d.capacidadeMaxKg(), "Capacidade máxima");
    }

    /** Ocupa a posição com um lote de {@code pesoKg}: livre e com capacidade suficiente. */
    public void ocupar(BigDecimal pesoKg) {
        if (ocupada) {
            throw new RegraDeNegocioException("A posição " + codigo + " já está ocupada");
        }
        if (pesoKg.compareTo(capacidadeMaxKg) > 0) {
            throw new RegraDeNegocioException("O lote excede a capacidade da posição " + codigo);
        }
        this.ocupada = true;
    }

    public void liberar() {
        this.ocupada = false;
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_posicao", id);
        retrato.put("codigo", codigo);
        retrato.put("corredor", corredor);
        retrato.put("prateleira", prateleira);
        retrato.put("nivel", nivel);
        retrato.put("capacidade_max_kg", capacidadeMaxKg);
        retrato.put("ocupada", ocupada);
        retrato.put("id_cd", centro.getId());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getCorredor() {
        return corredor;
    }

    public String getPrateleira() {
        return prateleira;
    }

    public int getNivel() {
        return nivel;
    }

    public BigDecimal getCapacidadeMaxKg() {
        return capacidadeMaxKg;
    }

    public boolean isOcupada() {
        return ocupada;
    }

    public CentroDistribuicao getCentro() {
        return centro;
    }
}
