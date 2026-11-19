package com.translog.frota.domain;

import java.time.LocalDate;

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

/**
 * Plano de manutenção preventiva (RF-14). Critério KM, TEMPO ou KM_OU_TEMPO. As colunas km_proxima e
 * data_proxima são NOT NULL no dicionário; a dimensão que o critério não usa recebe um valor-limite
 * (KM_SEM_CRITERIO / DATA_SEM_CRITERIO) que nunca vence (premissa, ver DECISOES.md).
 */
@Entity
@Table(name = "plano_manutencao")
public class PlanoManutencao {

    public static final int KM_SEM_CRITERIO = Integer.MAX_VALUE;
    public static final LocalDate DATA_SEM_CRITERIO = LocalDate.of(9999, 12, 31);
    public static final int KM_DE_AVISO = 1000;
    public static final int DIAS_DE_AVISO = 30;

    public record DadosPlano(String descricao, CriterioManutencao criterio, Integer intervaloKm,
            Integer intervaloDias, Integer kmUltimaManutencao, LocalDate dataUltimaManutencao) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plano")
    private Long id;

    @Column(name = "descricao", nullable = false)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(name = "criterio", nullable = false)
    private CriterioManutencao criterio;

    @Column(name = "intervalo_km")
    private Integer intervaloKm;

    @Column(name = "intervalo_dias")
    private Integer intervaloDias;

    @Column(name = "km_ultima_manutencao")
    private Integer kmUltimaManutencao;

    @Column(name = "data_ultima_manutencao")
    private LocalDate dataUltimaManutencao;

    @Column(name = "km_proxima", nullable = false)
    private int kmProxima;

    @Column(name = "data_proxima", nullable = false)
    private LocalDate dataProxima;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusPlano status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_veiculo")
    private Veiculo veiculo;

    protected PlanoManutencao() {
    }

    PlanoManutencao(Veiculo veiculo, DadosPlano d, LocalDate hoje) {
        boolean usaKm = d.criterio() != CriterioManutencao.TEMPO;
        boolean usaTempo = d.criterio() != CriterioManutencao.KM;
        if (usaKm && (d.intervaloKm() == null || d.intervaloKm() <= 0)) {
            throw new RegraDeNegocioException("Informe o intervalo em km (maior que zero) para o critério " + d.criterio());
        }
        if (usaTempo && (d.intervaloDias() == null || d.intervaloDias() <= 0)) {
            throw new RegraDeNegocioException("Informe o intervalo em dias (maior que zero) para o critério " + d.criterio());
        }
        if ((d.kmUltimaManutencao() == null) != (d.dataUltimaManutencao() == null)) {
            throw new RegraDeNegocioException("Km e data da última manutenção devem ser informados em conjunto");
        }
        if (d.kmUltimaManutencao() != null && d.kmUltimaManutencao() < 0) {
            throw new RegraDeNegocioException("O km da última manutenção não pode ser negativo");
        }
        if (d.dataUltimaManutencao() != null && d.dataUltimaManutencao().isAfter(hoje)) {
            throw new RegraDeNegocioException("A data da última manutenção não pode ser futura");
        }
        this.veiculo = veiculo;
        this.descricao = d.descricao();
        this.criterio = d.criterio();
        this.intervaloKm = usaKm ? d.intervaloKm() : null;
        this.intervaloDias = usaTempo ? d.intervaloDias() : null;
        this.kmUltimaManutencao = d.kmUltimaManutencao();
        this.dataUltimaManutencao = d.dataUltimaManutencao();
        calcularProximas(hoje);
        this.status = statusEm(hoje);
    }

    /** Próxima manutenção = última (ou o ponto atual, se nunca houve) + intervalo. */
    private void calcularProximas(LocalDate hoje) {
        int baseKm = kmUltimaManutencao != null ? kmUltimaManutencao : veiculo.getKmAtual();
        LocalDate baseData = dataUltimaManutencao != null ? dataUltimaManutencao : hoje;
        this.kmProxima = usaKm() ? baseKm + intervaloKm : KM_SEM_CRITERIO;
        this.dataProxima = usaTempo() ? baseData.plusDays(intervaloDias) : DATA_SEM_CRITERIO;
    }

    public boolean usaKm() {
        return criterio != CriterioManutencao.TEMPO;
    }

    public boolean usaTempo() {
        return criterio != CriterioManutencao.KM;
    }

    /** VENCIDO ao ultrapassar o km ou a data; PROXIMO_VENCIMENTO a 1.000 km ou 30 dias; senão EM_DIA. */
    public StatusPlano statusEm(LocalDate hoje) {
        int km = veiculo.getKmAtual();
        boolean vencido = (usaKm() && km > kmProxima) || (usaTempo() && hoje.isAfter(dataProxima));
        if (vencido) {
            return StatusPlano.VENCIDO;
        }
        boolean proximo = (usaKm() && kmProxima - km <= KM_DE_AVISO)
                || (usaTempo() && !dataProxima.isAfter(hoje.plusDays(DIAS_DE_AVISO)));
        return proximo ? StatusPlano.PROXIMO_VENCIMENTO : StatusPlano.EM_DIA;
    }

    /** Recalcula o status; devolve true se mudou. */
    public boolean recalcular(LocalDate hoje) {
        StatusPlano novo = statusEm(hoje);
        boolean mudou = novo != status;
        status = novo;
        return mudou;
    }

    /** Conclusão de OS preventiva: a última manutenção passa a ser o km atual e hoje (RF-15). */
    public void concluirManutencao(LocalDate hoje) {
        this.kmUltimaManutencao = veiculo.getKmAtual();
        this.dataUltimaManutencao = hoje;
        calcularProximas(hoje);
        this.status = statusEm(hoje);
    }

    public Long getId() {
        return id;
    }

    public String getDescricao() {
        return descricao;
    }

    public CriterioManutencao getCriterio() {
        return criterio;
    }

    public Integer getIntervaloKm() {
        return intervaloKm;
    }

    public Integer getIntervaloDias() {
        return intervaloDias;
    }

    public Integer getKmUltimaManutencao() {
        return kmUltimaManutencao;
    }

    public LocalDate getDataUltimaManutencao() {
        return dataUltimaManutencao;
    }

    public int getKmProxima() {
        return kmProxima;
    }

    public LocalDate getDataProxima() {
        return dataProxima;
    }

    public StatusPlano getStatus() {
        return status;
    }
}
