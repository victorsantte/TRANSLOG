package com.translog.comercial.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "contrato_cliente")
public class ContratoCliente {

    /** Percentual de alerta de SLA quando o contrato não informa (RN-15, D11). */
    public static final BigDecimal PERCENTUAL_ALERTA_PADRAO = BigDecimal.valueOf(20);

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    public record DadosContrato(String numeroContrato, LocalDate dataInicio, LocalDate dataFim, int prazoSlaHoras,
            BigDecimal percentualAlertaSla, BigDecimal percentualMultaAtraso, StatusContrato status) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_contrato")
    private Long id;

    @Column(name = "numero_contrato", nullable = false)
    private String numeroContrato;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "data_fim")
    private LocalDate dataFim;

    @Column(name = "prazo_sla_horas", nullable = false)
    private int prazoSlaHoras;

    @Column(name = "percentual_alerta_sla", nullable = false)
    private BigDecimal percentualAlertaSla;

    @Column(name = "percentual_multa_atraso", nullable = false)
    private BigDecimal percentualMultaAtraso;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusContrato status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cliente")
    private ClienteEmbarcador cliente;

    @OneToMany(mappedBy = "contrato", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<TabelaFrete> tabelas = new ArrayList<>();

    protected ContratoCliente() {
    }

    public ContratoCliente(DadosContrato dados) {
        aplicar(dados);
    }

    public void atualizar(DadosContrato dados) {
        aplicar(dados);
    }

    private void aplicar(DadosContrato d) {
        if (d.dataFim() != null && d.dataFim().isBefore(d.dataInicio())) {
            throw new RegraDeNegocioException("A data de fim do contrato não pode ser anterior ao início");
        }
        if (d.prazoSlaHoras() <= 0) {
            throw new RegraDeNegocioException("O prazo de SLA deve ser maior que zero");
        }
        BigDecimal alerta = d.percentualAlertaSla() == null ? PERCENTUAL_ALERTA_PADRAO : d.percentualAlertaSla();
        if (percentualInvalido(alerta) || percentualInvalido(d.percentualMultaAtraso())) {
            throw new RegraDeNegocioException("Os percentuais de alerta de SLA e de multa devem estar entre 0 e 100");
        }
        this.numeroContrato = d.numeroContrato();
        this.dataInicio = d.dataInicio();
        this.dataFim = d.dataFim();
        this.prazoSlaHoras = d.prazoSlaHoras();
        this.percentualAlertaSla = alerta;
        this.percentualMultaAtraso = d.percentualMultaAtraso();
        this.status = d.status();
    }

    private static boolean percentualInvalido(BigDecimal valor) {
        return valor.signum() < 0 || valor.compareTo(CEM) > 0;
    }

    void vincular(ClienteEmbarcador cliente) {
        this.cliente = cliente;
    }

    public void adicionarTabela(TabelaFrete tabela) {
        tabela.vincular(this);
        tabelas.add(tabela);
    }

    public TabelaFrete buscarTabela(Long idTabela) {
        return tabelas.stream().filter(t -> idTabela.equals(t.getId())).findFirst()
                .orElseThrow(() -> new NaoEncontradoException("Tabela de frete não encontrada neste contrato"));
    }

    public void removerTabela(Long idTabela) {
        tabelas.remove(buscarTabela(idTabela));
    }

    public boolean vigenteEm(LocalDate data) {
        return status == StatusContrato.ATIVO && !data.isBefore(dataInicio)
                && (dataFim == null || !data.isAfter(dataFim));
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_contrato", id);
        retrato.put("numero_contrato", numeroContrato);
        retrato.put("data_inicio", dataInicio.toString());
        retrato.put("data_fim", dataFim == null ? null : dataFim.toString());
        retrato.put("prazo_sla_horas", prazoSlaHoras);
        retrato.put("percentual_alerta_sla", percentualAlertaSla);
        retrato.put("percentual_multa_atraso", percentualMultaAtraso);
        retrato.put("status", status.name());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getNumeroContrato() {
        return numeroContrato;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public LocalDate getDataFim() {
        return dataFim;
    }

    public int getPrazoSlaHoras() {
        return prazoSlaHoras;
    }

    public BigDecimal getPercentualAlertaSla() {
        return percentualAlertaSla;
    }

    public BigDecimal getPercentualMultaAtraso() {
        return percentualMultaAtraso;
    }

    public StatusContrato getStatus() {
        return status;
    }

    public ClienteEmbarcador getCliente() {
        return cliente;
    }

    public List<TabelaFrete> getTabelas() {
        return tabelas;
    }
}
