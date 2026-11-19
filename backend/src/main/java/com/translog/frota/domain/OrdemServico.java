package com.translog.frota.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.annotations.UpdateTimestamp;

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
import jakarta.persistence.Version;

/** Ordem de serviço da oficina (RF-15, RN-10, RN-11). */
@Entity
@Table(name = "ordem_servico")
public class OrdemServico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_os")
    private Long id;

    @Column(name = "numero_os", nullable = false)
    private String numeroOs;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoOrdemServico tipo;

    @Column(name = "descricao", nullable = false)
    private String descricao;

    @Column(name = "defeito_critico", nullable = false)
    private boolean defeitoCritico;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusOrdemServico status;

    @Column(name = "data_abertura", nullable = false)
    private Instant dataAbertura;

    @Column(name = "data_conclusao")
    private Instant dataConclusao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_veiculo")
    private Veiculo veiculo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_plano")
    private PlanoManutencao plano;

    @Column(name = "id_usuario_responsavel", nullable = false)
    private Long idUsuarioResponsavel;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @OneToMany(mappedBy = "ordemServico", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ItemOrdemServico> itens = new ArrayList<>();

    protected OrdemServico() {
    }

    /**
     * Abre a OS. Defeito crítico bloqueia o veículo imediatamente; OS comum leva o veículo disponível
     * para a oficina. A OS preventiva exige o plano; a corretiva não pode ter plano.
     */
    public OrdemServico(String numeroOs, TipoOrdemServico tipo, String descricao, boolean defeitoCritico,
            Veiculo veiculo, PlanoManutencao plano, Long idUsuarioResponsavel, Instant agora) {
        if (tipo == TipoOrdemServico.PREVENTIVA && plano == null) {
            throw new RegraDeNegocioException("A OS preventiva exige o plano de manutenção");
        }
        if (tipo == TipoOrdemServico.CORRETIVA && plano != null) {
            throw new RegraDeNegocioException("A OS corretiva não pode ter plano de manutenção");
        }
        this.numeroOs = numeroOs;
        this.tipo = tipo;
        this.descricao = descricao;
        this.defeitoCritico = defeitoCritico;
        this.status = StatusOrdemServico.ABERTA;
        this.dataAbertura = agora;
        this.veiculo = veiculo;
        this.plano = plano;
        this.idUsuarioResponsavel = idUsuarioResponsavel;
        if (defeitoCritico) {
            veiculo.registrarDefeitoCritico("Defeito crítico - OS " + numeroOs);
        } else {
            veiculo.iniciarManutencao();
        }
    }

    public boolean estaAberta() {
        return status == StatusOrdemServico.ABERTA || status == StatusOrdemServico.EM_ANDAMENTO;
    }

    public void iniciar() {
        if (status != StatusOrdemServico.ABERTA) {
            throw new RegraDeNegocioException("Só uma OS aberta pode ser iniciada");
        }
        this.status = StatusOrdemServico.EM_ANDAMENTO;
    }

    /** Baixa de peça: decrementa o estoque (sem ficar negativo) e registra o item com o custo atual. */
    public ItemOrdemServico registrarItem(Peca peca, int quantidade) {
        exigirAberta();
        peca.baixar(quantidade);
        ItemOrdemServico item = new ItemOrdemServico(this, peca, quantidade);
        itens.add(item);
        return item;
    }

    /** Conclui a OS; a preventiva atualiza o plano (RF-15). O bloqueio por defeito crítico não é removido. */
    public void concluir(Instant agora, LocalDate hoje, boolean existeOutraOrdemAberta) {
        exigirAberta();
        this.status = StatusOrdemServico.CONCLUIDA;
        this.dataConclusao = agora;
        if (tipo == TipoOrdemServico.PREVENTIVA) {
            plano.concluirManutencao(hoje);
        }
        veiculo.finalizarManutencao(existeOutraOrdemAberta);
    }

    public void cancelar(boolean existeOutraOrdemAberta) {
        exigirAberta();
        this.status = StatusOrdemServico.CANCELADA;
        veiculo.finalizarManutencao(existeOutraOrdemAberta);
    }

    private void exigirAberta() {
        if (!estaAberta()) {
            throw new RegraDeNegocioException("A OS não está aberta (situação: " + status + ")");
        }
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_os", id);
        retrato.put("numero_os", numeroOs);
        retrato.put("tipo", tipo.name());
        retrato.put("defeito_critico", defeitoCritico);
        retrato.put("status", status.name());
        retrato.put("id_veiculo", veiculo.getId());
        retrato.put("id_plano", plano == null ? null : plano.getId());
        retrato.put("itens", itens.size());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getNumeroOs() {
        return numeroOs;
    }

    public TipoOrdemServico getTipo() {
        return tipo;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean isDefeitoCritico() {
        return defeitoCritico;
    }

    public StatusOrdemServico getStatus() {
        return status;
    }

    public Instant getDataAbertura() {
        return dataAbertura;
    }

    public Instant getDataConclusao() {
        return dataConclusao;
    }

    public Veiculo getVeiculo() {
        return veiculo;
    }

    public PlanoManutencao getPlano() {
        return plano;
    }

    public Long getIdUsuarioResponsavel() {
        return idUsuarioResponsavel;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public long getVersion() {
        return version;
    }

    public List<ItemOrdemServico> getItens() {
        return itens;
    }
}
