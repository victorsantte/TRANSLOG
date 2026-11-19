package com.translog.comercial.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

import com.translog.comum.domain.RegraDeNegocioException;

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

@Entity
@Table(name = "regra_precificacao")
public class RegraPrecificacao {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_regra")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_calculo", nullable = false)
    private TipoCalculo tipoCalculo;

    @Column(name = "uf_origem", nullable = false)
    private String ufOrigem;

    @Column(name = "uf_destino", nullable = false)
    private String ufDestino;

    @Column(name = "peso_min_kg", nullable = false)
    private BigDecimal pesoMinKg;

    @Column(name = "peso_max_kg", nullable = false)
    private BigDecimal pesoMaxKg;

    @Column(name = "valor_base", nullable = false)
    private BigDecimal valorBase;

    @Column(name = "valor_por_km", nullable = false)
    private BigDecimal valorPorKm;

    @Column(name = "valor_por_kg", nullable = false)
    private BigDecimal valorPorKg;

    @Column(name = "percentual_ad_valorem", nullable = false)
    private BigDecimal percentualAdValorem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_tabela_frete")
    private TabelaFrete tabela;

    protected RegraPrecificacao() {
    }

    public RegraPrecificacao(DadosRegra dados) {
        validar(dados);
        this.tipoCalculo = dados.tipoCalculo();
        this.ufOrigem = dados.ufOrigem();
        this.ufDestino = dados.ufDestino();
        this.pesoMinKg = dados.pesoMinKg();
        this.pesoMaxKg = dados.pesoMaxKg();
        this.valorBase = dados.valorBase();
        this.valorPorKm = dados.valorPorKm();
        this.valorPorKg = dados.valorPorKg();
        this.percentualAdValorem = dados.percentualAdValorem();
    }

    private static void validar(DadosRegra d) {
        if (!d.ufOrigem().matches("[A-Z]{2}") || !d.ufDestino().matches("[A-Z]{2}")) {
            throw new RegraDeNegocioException("UF de origem e de destino devem ter duas letras");
        }
        if (d.pesoMinKg().signum() < 0 || d.pesoMaxKg().compareTo(d.pesoMinKg()) < 0) {
            throw new RegraDeNegocioException("Faixa de peso inválida: o máximo deve ser maior ou igual ao mínimo");
        }
        if (d.valorBase().signum() < 0 || d.valorPorKm().signum() < 0 || d.valorPorKg().signum() < 0) {
            throw new RegraDeNegocioException("Valores da regra de precificação não podem ser negativos");
        }
        if (d.percentualAdValorem().signum() < 0 || d.percentualAdValorem().compareTo(CEM) > 0) {
            throw new RegraDeNegocioException("O percentual ad valorem deve estar entre 0 e 100");
        }
        boolean completa = switch (d.tipoCalculo()) {
            case FIXO -> d.valorBase().signum() > 0;
            case POR_KM -> d.valorPorKm().signum() > 0;
            case POR_KG -> d.valorPorKg().signum() > 0;
            case MISTO -> d.valorBase().signum() > 0 || d.valorPorKm().signum() > 0 || d.valorPorKg().signum() > 0;
        };
        if (!completa) {
            throw new RegraDeNegocioException("Informe o valor usado pelo tipo de cálculo " + d.tipoCalculo());
        }
    }

    void vincular(TabelaFrete tabela) {
        this.tabela = tabela;
    }

    /** A regra se aplica quando as UFs coincidem e o peso está na faixa (limites incluídos). */
    public boolean aplicavel(String ufOrigemViagem, String ufDestinoViagem, BigDecimal pesoKg) {
        return ufOrigem.equals(ufOrigemViagem) && ufDestino.equals(ufDestinoViagem)
                && pesoKg.compareTo(pesoMinKg) >= 0 && pesoKg.compareTo(pesoMaxKg) <= 0;
    }

    /** Valor do frete sem ad valorem: FIXO = base; POR_KM = km; POR_KG = kg; MISTO = base + km + kg. */
    public BigDecimal valorDoFrete(BigDecimal distanciaKm, BigDecimal pesoKg) {
        BigDecimal porKm = valorPorKm.multiply(distanciaKm);
        BigDecimal porKg = valorPorKg.multiply(pesoKg);
        BigDecimal valor = switch (tipoCalculo) {
            case FIXO -> valorBase;
            case POR_KM -> porKm;
            case POR_KG -> porKg;
            case MISTO -> valorBase.add(porKm).add(porKg);
        };
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    /** Ad valorem: percentual sobre o valor declarado da mercadoria. */
    public BigDecimal adValorem(BigDecimal valorMercadoria) {
        return valorMercadoria.multiply(percentualAdValorem).divide(CEM, 2, RoundingMode.HALF_UP);
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_regra", id);
        retrato.put("tipo_calculo", tipoCalculo.name());
        retrato.put("uf_origem", ufOrigem);
        retrato.put("uf_destino", ufDestino);
        retrato.put("peso_min_kg", pesoMinKg);
        retrato.put("peso_max_kg", pesoMaxKg);
        retrato.put("valor_base", valorBase);
        retrato.put("valor_por_km", valorPorKm);
        retrato.put("valor_por_kg", valorPorKg);
        retrato.put("percentual_ad_valorem", percentualAdValorem);
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public TipoCalculo getTipoCalculo() {
        return tipoCalculo;
    }

    public String getUfOrigem() {
        return ufOrigem;
    }

    public String getUfDestino() {
        return ufDestino;
    }

    public BigDecimal getPesoMinKg() {
        return pesoMinKg;
    }

    public BigDecimal getPesoMaxKg() {
        return pesoMaxKg;
    }

    public BigDecimal getValorBase() {
        return valorBase;
    }

    public BigDecimal getValorPorKm() {
        return valorPorKm;
    }

    public BigDecimal getValorPorKg() {
        return valorPorKg;
    }

    public BigDecimal getPercentualAdValorem() {
        return percentualAdValorem;
    }
}
